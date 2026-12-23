package com.devsenior.sillon.cita.service;

import com.devsenior.sillon.cita.dto.DatosRecordatorioCita;
import com.devsenior.sillon.cita.dto.RespuestaRecordatorio;
import com.devsenior.sillon.ia.AsistenteIA;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.LectorJsonIA;
import com.devsenior.sillon.ia.ServicioCreditosIA;
import com.devsenior.sillon.ia.dto.FacturaIA;
import com.devsenior.sillon.ia.dto.RespuestaIA;
import com.devsenior.sillon.ia.excepcion.RespuestaIaInvalidaException;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Orquesta la generación de borradores de recordatorio con IA siguiendo el orden de la Fase 7.
 */
@Service
public class RecordatorioService {

    private static final int MAXIMO_CARACTERES_MENSAJE = 700;
    private static final String NOMBRE_PROMPT = "recordatorio";
    private static final String MENSAJE_USUARIO_IA = "Redacta el borrador del recordatorio para esta cita.";

    private final CitaService citaService;
    private final ServicioCreditosIA servicioCreditosIA;
    private final BibliotecaPrompts bibliotecaPrompts;
    private final AsistenteIA asistenteIA;
    private final LectorJsonIA lectorJsonIA;

    public RecordatorioService(
            CitaService citaService,
            ServicioCreditosIA servicioCreditosIA,
            BibliotecaPrompts bibliotecaPrompts,
            AsistenteIA asistenteIA,
            LectorJsonIA lectorJsonIA
    ) {
        this.citaService = citaService;
        this.servicioCreditosIA = servicioCreditosIA;
        this.bibliotecaPrompts = bibliotecaPrompts;
        this.asistenteIA = asistenteIA;
        this.lectorJsonIA = lectorJsonIA;
    }

    /**
     * Genera un borrador de recordatorio para una cita válida sin envolver la llamada a IA en una transacción.
     */
    public RespuestaRecordatorio generarBorrador(Long salonId, Long citaId) {
        // 1. Validar dominio (404 si no existe o es de otro salón; 409 si no es PENDIENTE o CONFIRMADA).
        DatosRecordatorioCita datos = citaService.obtenerDatosRecordatorio(salonId, citaId);

        // 2. Verificar saldo de créditos antes de llamar a la IA (402 si no hay créditos).
        servicioCreditosIA.verificar(salonId);

        // 3. Cargar prompt y llamar a la IA (503 si ningún proveedor responde).
        String instrucciones = bibliotecaPrompts.cargar(NOMBRE_PROMPT, Map.of(
                "salon", datos.nombreSalon(),
                "cliente", datos.nombreCliente(),
                "datos", datos.datos()
        ));
        RespuestaIA respuestaIa = asistenteIA.completar(instrucciones, MENSAJE_USUARIO_IA);

        // 4. Consumir 1 crédito solo cuando la IA ya respondió.
        int creditosRestantes = servicioCreditosIA.consumir(salonId);

        // 5. Leer y validar el JSON y la regla de máximo 700 caracteres (502 si falla).
        RespuestaRecordatorioIA borrador = lectorJsonIA.leer(respuestaIa, RespuestaRecordatorioIA.class);
        String mensaje = validarMensaje(borrador);

        // 6. Responder con los datos del recordatorio, créditos restantes y factura.
        return new RespuestaRecordatorio(
                citaId,
                datos.telefonoCliente(),
                mensaje,
                creditosRestantes,
                FacturaIA.de(respuestaIa)
        );
    }

    private String validarMensaje(RespuestaRecordatorioIA borrador) {
        if (borrador == null || borrador.mensaje() == null || borrador.mensaje().isBlank()) {
            throw new RespuestaIaInvalidaException("La IA devolvió un mensaje de recordatorio vacío.");
        }
        String mensajeLimpio = borrador.mensaje().trim();
        if (mensajeLimpio.length() > MAXIMO_CARACTERES_MENSAJE) {
            throw new RespuestaIaInvalidaException(
                    "El mensaje de recordatorio excede el máximo de " + MAXIMO_CARACTERES_MENSAJE + " caracteres.");
        }
        return mensajeLimpio;
    }

    public record RespuestaRecordatorioIA(String mensaje) {
    }
}
