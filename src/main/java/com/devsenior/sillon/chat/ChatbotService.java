package com.devsenior.sillon.chat;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.devsenior.sillon.chat.dto.ChatDTO;
import com.devsenior.sillon.chat.dto.ChatRequest;
import com.devsenior.sillon.ia.AsistenteIA;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.LectorJsonIA;
import com.devsenior.sillon.ia.RespuestaIA;
import com.devsenior.sillon.ia.RespuestaIAInvalidaException;
import com.devsenior.sillon.ia.dto.FacturaIA;
import com.devsenior.sillon.publico.CatalogoService;
import com.devsenior.sillon.salon.CreditosService;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.TextoHorario;

/**
 * Chatbot del salón. Responde con el catálogo real de la base de datos, no agenda ni cambia citas (escala), y
 * aplica en Java la regla anti-promesas: un prompt pide, solo el código garantiza.
 */
@Service
public class ChatbotService {

    record RespuestaChatbotIA(String respuesta, Boolean escalar) {
    }

    static final List<String> PROMESAS_PROHIBIDAS =
            List.of("descuento", "cupón", "cupon", "gratis", "promoción", "promocion", "reembols");
    static final String RESPUESTA_SEGURA =
            "Gracias por escribirnos. Una persona del salón revisará su mensaje y lo contactará pronto.";

    private final CatalogoService catalogoService;
    private final CreditosService creditosService;
    private final SolicitudService solicitudService;
    private final AsistenteIA asistenteIA;
    private final BibliotecaPrompts bibliotecaPrompts;
    private final LectorJsonIA lectorJsonIA;

    public ChatbotService(CatalogoService catalogoService, CreditosService creditosService,
                          SolicitudService solicitudService, AsistenteIA asistenteIA,
                          BibliotecaPrompts bibliotecaPrompts, LectorJsonIA lectorJsonIA) {
        this.catalogoService = catalogoService;
        this.creditosService = creditosService;
        this.solicitudService = solicitudService;
        this.asistenteIA = asistenteIA;
        this.bibliotecaPrompts = bibliotecaPrompts;
        this.lectorJsonIA = lectorJsonIA;
    }

    /**
     * Orden: el salón existe (404) → créditos (402) → prompt y llamada a la IA → consumir el crédito → leer y
     * validar el JSON (502) → regla anti-promesas y escalamiento.
     */
    public ChatDTO responder(String slug, ChatRequest request) {
        Salon salon = catalogoService.buscarPorSlug(slug);
        creditosService.verificar(salon.getId());

        String instrucciones = bibliotecaPrompts.cargar("chatbot", Map.of(
                "salon", salon.getNombre(),
                "direccion", salon.getDireccion() + ", " + salon.getCiudad(),
                "horario", TextoHorario.describir(salon.getConfiguracion()),
                "catalogo", catalogoService.textoCatalogo(salon.getId()),
                "cliente", request.clienteNombre()));
        RespuestaIA respuesta = asistenteIA.completar(instrucciones, comoConversacion(request.historial()));
        creditosService.consumir(salon.getId());

        RespuestaChatbotIA chatbot = lectorJsonIA.leer(respuesta, RespuestaChatbotIA.class);
        if (chatbot.respuesta() == null || chatbot.respuesta().isBlank() || chatbot.escalar() == null) {
            throw new RespuestaIAInvalidaException(respuesta.proveedor(), respuesta.texto());
        }
        FacturaIA factura = FacturaIA.de(respuesta);

        if (prometeAlgoNoPermitido(chatbot.respuesta())) {
            Long solicitudId = escalar(salon, request, MotivoSolicitud.REGLA_DE_SEGURIDAD);
            return new ChatDTO(RESPUESTA_SEGURA, true, solicitudId, factura);
        }
        if (chatbot.escalar()) {
            Long solicitudId = escalar(salon, request, MotivoSolicitud.PEDIDO_POR_IA);
            return new ChatDTO(chatbot.respuesta().strip(), true, solicitudId, factura);
        }
        return new ChatDTO(chatbot.respuesta().strip(), false, null, factura);
    }

    /**
     * El falso positivo (bloquear una respuesta inocente que menciona "descuento") se acepta a propósito.
     */
    static boolean prometeAlgoNoPermitido(String respuesta) {
        String texto = respuesta.toLowerCase(Locale.ROOT);
        return PROMESAS_PROHIBIDAS.stream().anyMatch(texto::contains);
    }

    /**
     * Un solo mensaje con una línea por turno. El texto del cliente nunca va dentro de las instrucciones.
     */
    static String comoConversacion(List<ChatRequest.Turno> historial) {
        return historial.stream()
                .map(turno -> (turno.rol() == ChatRequest.RolTurno.CLIENTE ? "Cliente: " : "Asistente: ") + turno.texto())
                .collect(Collectors.joining("\n"));
    }

    private Long escalar(Salon salon, ChatRequest request, MotivoSolicitud motivo) {
        String mensajesDelCliente = request.historial().stream()
                .filter(turno -> turno.rol() == ChatRequest.RolTurno.CLIENTE)
                .map(ChatRequest.Turno::texto)
                .collect(Collectors.joining(" | "));
        return solicitudService.crear(salon.getId(), request.clienteNombre(), request.clienteContacto(),
                mensajesDelCliente, motivo).id();
    }
}
