package com.devsenior.sillon.chat;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.devsenior.sillon.compartido.Textos;
import com.devsenior.sillon.ia.AsistenteIa;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.LectorJson;
import com.devsenior.sillon.ia.MensajeIa;
import com.devsenior.sillon.ia.RespuestaIa;
import com.devsenior.sillon.ia.RolMensaje;
import com.devsenior.sillon.ia.SolicitudIa;
import com.devsenior.sillon.publico.CatalogoPublicoServicio;
import com.devsenior.sillon.publico.ConocimientoSalon;
import com.devsenior.sillon.salon.CreditoServicio;

/**
 * Responde al cliente con los datos reales del salón y pasa a una persona lo que no puede resolver. No abre
 * transacción: la IA puede tardar en responder.
 */
@Service
public class ChatbotServicio {

    private final CatalogoPublicoServicio catalogoPublicoServicio;
    private final CreditoServicio creditoServicio;
    private final BibliotecaPrompts bibliotecaPrompts;
    private final AsistenteIa asistenteIa;
    private final LectorJson lectorJson;
    private final ReglaAntiPromesas reglaAntiPromesas;
    private final SolicitudServicio solicitudServicio;

    public ChatbotServicio(CatalogoPublicoServicio catalogoPublicoServicio, CreditoServicio creditoServicio,
            BibliotecaPrompts bibliotecaPrompts, AsistenteIa asistenteIa, LectorJson lectorJson,
            ReglaAntiPromesas reglaAntiPromesas, SolicitudServicio solicitudServicio) {
        this.catalogoPublicoServicio = catalogoPublicoServicio;
        this.creditoServicio = creditoServicio;
        this.bibliotecaPrompts = bibliotecaPrompts;
        this.asistenteIa = asistenteIa;
        this.lectorJson = lectorJson;
        this.reglaAntiPromesas = reglaAntiPromesas;
        this.solicitudServicio = solicitudServicio;
    }

    /** El crédito se consume apenas la IA responde, antes de saber si la respuesta sirve: el proveedor ya la cobró. */
    public ChatRespuesta conversar(String slug, ChatPeticion peticion) {
        ConocimientoSalon salon = catalogoPublicoServicio.conocimiento(slug);
        creditoServicio.verificar(salon.salonId());
        RespuestaIa respuestaIa = asistenteIa.responder(solicitud(salon, peticion));
        creditoServicio.consumir(salon.salonId());
        RespuestaChatbot respuesta = lectorJson.leer(respuestaIa.texto(), RespuestaChatbot.class);

        // La regla va primero: aunque la IA pida escalar, su texto no puede prometer nada
        if (reglaAntiPromesas.incumple(respuesta.respuesta())) {
            return new ChatRespuesta(ReglaAntiPromesas.MENSAJE_SEGURO, true,
                    solicitudServicio.crear(salon.salonId(), peticion, MotivoSolicitud.REGLA_DE_SEGURIDAD),
                    respuestaIa.factura());
        }
        if (respuesta.escalar()) {
            return new ChatRespuesta(respuesta.respuesta(), true,
                    solicitudServicio.crear(salon.salonId(), peticion, MotivoSolicitud.PEDIDO_POR_IA),
                    respuestaIa.factura());
        }
        return new ChatRespuesta(respuesta.respuesta(), false, null, respuestaIa.factura());
    }

    /** Las instrucciones llevan solo datos del salón. Lo que escribió el cliente, también su nombre, va aparte. */
    private SolicitudIa solicitud(ConocimientoSalon salon, ChatPeticion peticion) {
        String instrucciones = bibliotecaPrompts.cargar("chatbot", Map.of(
                "salon", salon.nombre(),
                "direccion", salon.direccion(),
                "horario", salon.horario(),
                "catalogo", salon.catalogo()));
        return new SolicitudIa(instrucciones, List.of(new MensajeIa(RolMensaje.CLIENTE, conversacion(peticion))));
    }

    /** Una línea por turno: así un cliente no puede inventar un turno del asistente con un salto de línea. */
    private static String conversacion(ChatPeticion peticion) {
        return "Nombre del cliente: " + Textos.enUnaLinea(peticion.clienteNombre()) + "\n\n"
                + peticion.historial().stream()
                        .map(turno -> (turno.rol() == RolMensaje.CLIENTE ? "Cliente: " : "Asistente: ")
                                + Textos.enUnaLinea(turno.texto()))
                        .collect(Collectors.joining("\n"));
    }
}
