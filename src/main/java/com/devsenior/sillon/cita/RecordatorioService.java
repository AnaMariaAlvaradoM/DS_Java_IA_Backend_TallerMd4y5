package com.devsenior.sillon.cita;

import com.devsenior.sillon.cita.dto.DatosCitaVerificada;
import com.devsenior.sillon.cita.dto.RecordatorioResponse;
import com.devsenior.sillon.compartido.excepcion.PasarelaException;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.LectorJsonIa;
import com.devsenior.sillon.ia.MotorIaService;
import com.devsenior.sillon.ia.RespuestaIa;
import com.devsenior.sillon.salon.CreditosIaService;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Genera borradores de recordatorio de cita con datos verificados y consumo de créditos de IA.
 * No abre transacciones alrededor de la llamada HTTP al motor de IA.
 */
@Service
public class RecordatorioService {

    private static final String PROMPT_RECORDATORIO = "recordatorio";
    private static final String MENSAJE_INSTRUCCION_USUARIO = "Redacta el borrador de recordatorio para la cita.";
    private static final int MAX_CARACTERES_MENSAJE = 700;

    private final CitaService citaService;
    private final FormateadorDatosCita formateadorDatosCita;
    private final CreditosIaService creditosIaService;
    private final BibliotecaPrompts bibliotecaPrompts;
    private final MotorIaService motorIaService;
    private final LectorJsonIa lectorJsonIa;

    public RecordatorioService(
            CitaService citaService,
            FormateadorDatosCita formateadorDatosCita,
            CreditosIaService creditosIaService,
            BibliotecaPrompts bibliotecaPrompts,
            MotorIaService motorIaService,
            LectorJsonIa lectorJsonIa
    ) {
        this.citaService = citaService;
        this.formateadorDatosCita = formateadorDatosCita;
        this.creditosIaService = creditosIaService;
        this.bibliotecaPrompts = bibliotecaPrompts;
        this.motorIaService = motorIaService;
        this.lectorJsonIa = lectorJsonIa;
    }

    public RecordatorioResponse generarRecordatorio(Long salonId, Long citaId) {
        DatosCitaVerificada datos = citaService.obtenerCitaParaRecordatorio(salonId, citaId);
        creditosIaService.verificarCreditos(salonId);

        String datosVerificados = formateadorDatosCita.formatear(datos);
        String promptSistema = bibliotecaPrompts.cargar(PROMPT_RECORDATORIO, Map.of(
                "salon", datos.salonNombre(),
                "cliente", datos.clienteNombre(),
                "datos", datosVerificados
        ));

        RespuestaIa respuestaIa = motorIaService.generar(promptSistema, MENSAJE_INSTRUCCION_USUARIO);
        int creditosRestantes = creditosIaService.consumirCredito(salonId);

        RespuestaRecordatorioIa respuestaJson = lectorJsonIa.leer(
                respuestaIa,
                RespuestaRecordatorioIa.class,
                "mensaje"
        );
        String mensaje = respuestaJson.mensaje() != null ? respuestaJson.mensaje().trim() : "";
        if (mensaje.isEmpty() || mensaje.length() > MAX_CARACTERES_MENSAJE) {
            throw new PasarelaException(
                    "El mensaje de recordatorio generado por la IA debe tener entre 1 y 700 caracteres"
            );
        }

        return new RecordatorioResponse(
                datos.citaId(),
                datos.clienteTelefono(),
                mensaje,
                creditosRestantes,
                respuestaIa.factura()
        );
    }

    record RespuestaRecordatorioIa(String mensaje) {
    }
}
