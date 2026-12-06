package com.devsenior.sillon.cita;

import java.util.Map;

import org.springframework.stereotype.Service;

import com.devsenior.sillon.cita.dto.DatosRecordatorio;
import com.devsenior.sillon.cita.dto.RecordatorioDTO;
import com.devsenior.sillon.ia.AsistenteIA;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.LectorJsonIA;
import com.devsenior.sillon.ia.RespuestaIA;
import com.devsenior.sillon.ia.RespuestaIAInvalidaException;
import com.devsenior.sillon.ia.dto.FacturaIA;
import com.devsenior.sillon.salon.CreditosService;

/**
 * Recordatorio con IA. Java arma los datos verificados y la IA solo redacta el borrador; una persona lo
 * aprueba (Sillón no lo envía). Sin @Transactional: la IA puede tardar.
 */
@Service
public class RecordatorioService {

    record RespuestaRecordatorioIA(String mensaje) {
    }

    static final int MAXIMO_CARACTERES = 700;
    private static final String PEDIDO = "Redacta el borrador del recordatorio de esta cita.";

    private final CitaService citaService;
    private final CreditosService creditosService;
    private final AsistenteIA asistenteIA;
    private final BibliotecaPrompts bibliotecaPrompts;
    private final LectorJsonIA lectorJsonIA;

    public RecordatorioService(CitaService citaService, CreditosService creditosService, AsistenteIA asistenteIA,
                               BibliotecaPrompts bibliotecaPrompts, LectorJsonIA lectorJsonIA) {
        this.citaService = citaService;
        this.creditosService = creditosService;
        this.asistenteIA = asistenteIA;
        this.bibliotecaPrompts = bibliotecaPrompts;
        this.lectorJsonIA = lectorJsonIA;
    }

    /**
     * Orden: validar la cita (404/409) → verificar créditos (402) → prompt y llamada a la IA → consumir el
     * crédito → leer y validar el JSON (502) → responder.
     */
    public RecordatorioDTO generar(Long salonId, Long citaId) {
        DatosRecordatorio datos = citaService.datosRecordatorio(salonId, citaId);
        creditosService.verificar(salonId);

        String instrucciones = bibliotecaPrompts.cargar("recordatorio", Map.of(
                "salon", datos.salonNombre(),
                "cliente", datos.clienteNombre(),
                "datos", datos.datos()));
        RespuestaIA respuesta = asistenteIA.completar(instrucciones, PEDIDO);
        int creditosRestantes = creditosService.consumir(salonId);

        String mensaje = lectorJsonIA.leer(respuesta, RespuestaRecordatorioIA.class).mensaje();
        if (mensaje == null || mensaje.isBlank() || mensaje.strip().length() > MAXIMO_CARACTERES) {
            throw new RespuestaIAInvalidaException(respuesta.proveedor(), respuesta.texto());
        }
        return new RecordatorioDTO(datos.citaId(), datos.clienteTelefono(), mensaje.strip(), creditosRestantes,
                FacturaIA.de(respuesta));
    }
}
