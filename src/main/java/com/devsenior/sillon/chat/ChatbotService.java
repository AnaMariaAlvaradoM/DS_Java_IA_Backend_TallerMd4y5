package com.devsenior.sillon.chat;

import com.devsenior.sillon.chat.dto.ChatRequest;
import com.devsenior.sillon.chat.dto.ChatResponse;
import com.devsenior.sillon.chat.dto.ConocimientoSalonChat;
import com.devsenior.sillon.chat.dto.SolicitudContactoResponse;
import com.devsenior.sillon.chat.dto.TurnoChatDto;
import com.devsenior.sillon.compartido.excepcion.PasarelaException;
import com.devsenior.sillon.compartido.excepcion.SolicitudInvalidaException;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.LectorJsonIa;
import com.devsenior.sillon.ia.MotorIaService;
import com.devsenior.sillon.ia.RespuestaIa;
import com.devsenior.sillon.publico.CatalogoService;
import com.devsenior.sillon.salon.CreditosIaService;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Orquesta las conversaciones públicas del chatbot aplicando el catálogo verificado y la regla anti-promesas.
 * No abre transacciones de base de datos durante la llamada HTTP al motor de IA.
 */
@Service
public class ChatbotService {

    private static final String PROMPT_CHATBOT = "chatbot";
    private static final int MAX_CARACTERES_MENSAJES_SOLICITUD = 2000;
    private static final List<String> PALABRAS_PROHIBIDAS = List.of(
            "descuento",
            "cupón",
            "cupon",
            "gratis",
            "promoción",
            "promocion",
            "reembols"
    );
    private static final String MENSAJE_SEGURO =
            "Para consultas sobre precios especiales o condiciones particulares, "
                    + "una persona de nuestro equipo se pondrá en contacto con usted.";

    private final CatalogoService catalogoService;
    private final CreditosIaService creditosIaService;
    private final BibliotecaPrompts bibliotecaPrompts;
    private final MotorIaService motorIaService;
    private final LectorJsonIa lectorJsonIa;
    private final SolicitudContactoService solicitudContactoService;

    public ChatbotService(
            CatalogoService catalogoService,
            CreditosIaService creditosIaService,
            BibliotecaPrompts bibliotecaPrompts,
            MotorIaService motorIaService,
            LectorJsonIa lectorJsonIa,
            SolicitudContactoService solicitudContactoService
    ) {
        this.catalogoService = catalogoService;
        this.creditosIaService = creditosIaService;
        this.bibliotecaPrompts = bibliotecaPrompts;
        this.motorIaService = motorIaService;
        this.lectorJsonIa = lectorJsonIa;
        this.solicitudContactoService = solicitudContactoService;
    }

    public ChatResponse conversar(String slug, ChatRequest request) {
        validarHistorial(request);

        ConocimientoSalonChat conocimiento = catalogoService.obtenerConocimientoParaChat(slug);
        creditosIaService.verificarCreditos(conocimiento.salonId());

        String promptSistema = bibliotecaPrompts.cargar(PROMPT_CHATBOT, Map.of(
                "salon", conocimiento.salonNombre(),
                "direccion", conocimiento.direccion(),
                "horario", conocimiento.horario(),
                "catalogo", conocimiento.catalogo(),
                "cliente", request.clienteNombre().trim()
        ));
        String historialFormateado = formatearHistorial(request.historial());

        RespuestaIa respuestaIa = motorIaService.generar(promptSistema, historialFormateado);
        creditosIaService.consumirCredito(conocimiento.salonId());

        RespuestaChatbotIa respuestaJson = lectorJsonIa.leer(
                respuestaIa,
                RespuestaChatbotIa.class,
                "respuesta",
                "escalar"
        );
        if (respuestaJson.respuesta() == null || respuestaJson.respuesta().isBlank() || respuestaJson.escalar() == null) {
            throw new PasarelaException("La IA devolvió una respuesta incompleta para el chatbot");
        }

        String respuestaTexto = respuestaJson.respuesta().trim();
        boolean activaReglaSeguridad = contienePromesaProhibida(respuestaTexto);
        boolean escalado = activaReglaSeguridad || Boolean.TRUE.equals(respuestaJson.escalar());
        String respuestaFinal = activaReglaSeguridad ? MENSAJE_SEGURO : respuestaTexto;

        Long solicitudId = null;
        if (escalado) {
            MotivoSolicitud motivo = activaReglaSeguridad
                    ? MotivoSolicitud.REGLA_DE_SEGURIDAD
                    : MotivoSolicitud.PEDIDO_POR_IA;
            String mensajesCliente = extraerMensajesCliente(request.historial());
            SolicitudContactoResponse solicitud = solicitudContactoService.crear(
                    conocimiento.salonId(),
                    request.clienteNombre(),
                    request.clienteContacto(),
                    mensajesCliente,
                    motivo
            );
            solicitudId = solicitud.id();
        }

        return new ChatResponse(respuestaFinal, escalado, solicitudId, respuestaIa.factura());
    }

    private void validarHistorial(ChatRequest request) {
        if (request == null || request.historial() == null || request.historial().isEmpty()) {
            throw new SolicitudInvalidaException("El historial no puede estar vacío");
        }
        for (TurnoChatDto turno : request.historial()) {
            if (turno == null || !turno.esRolValido() || turno.texto() == null || turno.texto().isBlank()) {
                throw new SolicitudInvalidaException("Cada turno del historial debe tener rol CLIENTE o ASISTENTE y texto válido");
            }
        }
    }

    private String formatearHistorial(List<TurnoChatDto> historial) {
        return historial.stream()
                .map(turno -> (turno.esCliente() ? "Cliente: " : "Asistente: ") + turno.texto().trim())
                .collect(Collectors.joining("\n"));
    }

    private boolean contienePromesaProhibida(String texto) {
        String normalizada = texto.toLowerCase(Locale.ROOT);
        for (String prohibida : PALABRAS_PROHIBIDAS) {
            if (normalizada.contains(prohibida)) {
                return true;
            }
        }
        return false;
    }

    private String extraerMensajesCliente(List<TurnoChatDto> historial) {
        String mensajes = historial.stream()
                .filter(TurnoChatDto::esCliente)
                .map(turno -> turno.texto().trim())
                .collect(Collectors.joining("\n"));
        if (mensajes.isBlank()) {
            return "Conversación de chat con el cliente.";
        }
        return mensajes.length() > MAX_CARACTERES_MENSAJES_SOLICITUD
                ? mensajes.substring(0, MAX_CARACTERES_MENSAJES_SOLICITUD)
                : mensajes;
    }

    record RespuestaChatbotIa(String respuesta, Boolean escalar) {
    }
}
