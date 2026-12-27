package com.devsenior.sillon.cita;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.devsenior.sillon.ia.AsistenteIa;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.LectorJson;
import com.devsenior.sillon.ia.MensajeIa;
import com.devsenior.sillon.ia.RespuestaIa;
import com.devsenior.sillon.ia.RolMensaje;
import com.devsenior.sillon.ia.SolicitudIa;
import com.devsenior.sillon.salon.CreditoServicio;

/** Pide a la IA el borrador del recordatorio. No abre transacción: la IA puede tardar en responder. */
@Service
public class RecordatorioServicio {

    private final CitaServicio citaServicio;
    private final CreditoServicio creditoServicio;
    private final BibliotecaPrompts bibliotecaPrompts;
    private final AsistenteIa asistenteIa;
    private final LectorJson lectorJson;

    public RecordatorioServicio(CitaServicio citaServicio, CreditoServicio creditoServicio,
            BibliotecaPrompts bibliotecaPrompts, AsistenteIa asistenteIa, LectorJson lectorJson) {
        this.citaServicio = citaServicio;
        this.creditoServicio = creditoServicio;
        this.bibliotecaPrompts = bibliotecaPrompts;
        this.asistenteIa = asistenteIa;
        this.lectorJson = lectorJson;
    }

    /** El crédito se consume apenas la IA responde, antes de saber si el mensaje sirve: el proveedor ya la cobró. */
    public RecordatorioRespuesta generar(Long salonId, Long citaId) {
        DatosRecordatorio cita = citaServicio.datosParaRecordatorio(salonId, citaId);
        creditoServicio.verificar(salonId);
        RespuestaIa respuesta = asistenteIa.responder(solicitud(cita));
        int creditosRestantes = creditoServicio.consumir(salonId);
        String mensaje = lectorJson.leer(respuesta.texto(), MensajeRecordatorio.class).mensaje();
        return new RecordatorioRespuesta(citaId, cita.clienteTelefono(), mensaje, creditosRestantes,
                respuesta.factura());
    }

    /** El nombre va en el mensaje y no en las instrucciones, porque lo escribió el cliente. */
    private SolicitudIa solicitud(DatosRecordatorio cita) {
        String instrucciones = bibliotecaPrompts.cargar("recordatorio",
                Map.of("salon", cita.salonNombre(), "datos", cita.datos()));
        return new SolicitudIa(instrucciones,
                List.of(new MensajeIa(RolMensaje.CLIENTE, "Nombre del cliente: " + cita.clienteNombre())));
    }
}
