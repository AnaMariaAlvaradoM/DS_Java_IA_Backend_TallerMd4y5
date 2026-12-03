package com.devsenior.sillon.chat;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.RespuestaIaInvalidaException;
import com.devsenior.sillon.ia.AsistenteIa;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.CreditoService;
import com.devsenior.sillon.ia.LectorJson;
import com.devsenior.sillon.ia.MensajeIa;
import com.devsenior.sillon.ia.RespuestaProveedor;
import com.devsenior.sillon.publico.CatalogoSalonResponse;
import com.devsenior.sillon.publico.PublicoService;
import com.devsenior.sillon.publico.ServicioPublicoResponse;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

import tools.jackson.databind.JsonNode;

@Service
public class ChatService {

    static final String MENSAJE_SEGURO = "No puedo ofrecer ni confirmar beneficios especiales. "
            + "Una persona del salón revisará su solicitud y lo contactará pronto.";

    private static final Pattern PROMESA = Pattern.compile(
            "descuento|cup[oó]n|gratis|promoci[oó]n|reembols",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final int MAX_MENSAJES_SOLICITUD = 2000;
    private static final Locale ESPANOL_COLOMBIA = Locale.forLanguageTag("es-CO");

    private final SalonRepository salonRepository;
    private final PublicoService publicoService;
    private final CreditoService creditoService;
    private final AsistenteIa asistenteIa;
    private final BibliotecaPrompts bibliotecaPrompts;
    private final LectorJson lectorJson;
    private final SolicitudService solicitudService;

    public ChatService(SalonRepository salonRepository, PublicoService publicoService,
                       CreditoService creditoService, AsistenteIa asistenteIa,
                       BibliotecaPrompts bibliotecaPrompts, LectorJson lectorJson,
                       SolicitudService solicitudService) {
        this.salonRepository = salonRepository;
        this.publicoService = publicoService;
        this.creditoService = creditoService;
        this.asistenteIa = asistenteIa;
        this.bibliotecaPrompts = bibliotecaPrompts;
        this.lectorJson = lectorJson;
        this.solicitudService = solicitudService;
    }

    public ChatResponse chat(String slug, ChatRequest request) {
        Salon salon = salonRepository.findBySlug(slug)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el salón"));
        Long salonId = salon.getId();

        creditoService.verificar(salonId);

        CatalogoSalonResponse catalogo = publicoService.catalogo(slug);
        String prompt = bibliotecaPrompts.renderizar("chatbot", Map.of(
                "salon", catalogo.nombre(),
                "direccion", direccion(catalogo),
                "horario", catalogo.horario(),
                "catalogo", catalogoTexto(catalogo.servicios()),
                "cliente", request.clienteNombre().strip()));

        RespuestaProveedor respuesta = asistenteIa.responder(List.of(
                MensajeIa.sistema(prompt),
                MensajeIa.usuario(historial(request.historial()))));

        creditoService.consumir(salonId);

        JsonNode json = lectorJson.leer(respuesta.contenido());
        String texto = json.path("respuesta").asString("").strip();
        JsonNode escalar = json.path("escalar");
        if (texto.isBlank() || !escalar.isBoolean()) {
            throw new RespuestaIaInvalidaException("La IA no devolvió una respuesta de chat válida");
        }

        String mensajesCliente = mensajesCliente(request.historial());

        if (PROMESA.matcher(texto).find()) {
            Long solicitudId = solicitudService.crear(salonId, request.clienteNombre(),
                    request.clienteContacto(), mensajesCliente, MotivoSolicitud.REGLA_DE_SEGURIDAD);
            return new ChatResponse(MENSAJE_SEGURO, true, solicitudId, respuesta.factura());
        }

        if (escalar.asBoolean()) {
            Long solicitudId = solicitudService.crear(salonId, request.clienteNombre(),
                    request.clienteContacto(), mensajesCliente, MotivoSolicitud.PEDIDO_POR_IA);
            return new ChatResponse(texto, true, solicitudId, respuesta.factura());
        }

        return new ChatResponse(texto, false, null, respuesta.factura());
    }

    private String historial(List<TurnoChat> historial) {
        return historial.stream()
                .map(turno -> (turno.rol() == RolChat.CLIENTE ? "Cliente: " : "Asistente: ")
                        + turno.texto().strip())
                .collect(Collectors.joining("\n"));
    }

    private String mensajesCliente(List<TurnoChat> historial) {
        String mensajes = historial.stream()
                .filter(turno -> turno.rol() == RolChat.CLIENTE)
                .map(turno -> turno.texto().strip())
                .filter(texto -> !texto.isBlank())
                .collect(Collectors.joining("\n"));

        return recortar(mensajes, MAX_MENSAJES_SOLICITUD);
    }

    private String catalogoTexto(List<ServicioPublicoResponse> servicios) {
        if (servicios == null || servicios.isEmpty()) {
            return "Sin servicios activos";
        }
        return servicios.stream()
                .map(servicio -> servicio.nombre()
                        + " - " + servicio.duracionMinutos() + " minutos - "
                        + String.format(ESPANOL_COLOMBIA, "$%,d", servicio.precio()))
                .collect(Collectors.joining("\n"));
    }

    private String direccion(CatalogoSalonResponse catalogo) {
        String direccion = catalogo.direccion() == null ? "" : catalogo.direccion().strip();
        String ciudad = catalogo.ciudad() == null ? "" : catalogo.ciudad().strip();
        if (direccion.isBlank()) {
            return ciudad.isBlank() ? "Sin dirección registrada" : ciudad;
        }
        return ciudad.isBlank() ? direccion : direccion + ", " + ciudad;
    }

    private String recortar(String texto, int maximo) {
        String limpio = texto == null ? "" : texto.strip();
        return limpio.length() <= maximo ? limpio : limpio.substring(0, maximo);
    }
}
