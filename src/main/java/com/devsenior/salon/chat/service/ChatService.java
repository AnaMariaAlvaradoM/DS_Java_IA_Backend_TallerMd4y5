package com.devsenior.salon.chat.service;

import java.text.Normalizer;
import java.text.NumberFormat;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.devsenior.salon.chat.dto.ChatRequest;
import com.devsenior.salon.chat.dto.ChatResponse;
import com.devsenior.salon.chat.dto.TurnoChatRequest;
import com.devsenior.salon.chat.model.MotivoSolicitud;
import com.devsenior.salon.chat.model.RolTurnoChat;
import com.devsenior.salon.chat.model.SolicitudContacto;
import com.devsenior.salon.common.exeption.ResourceNotFoundException;
import com.devsenior.salon.ia.exception.RespuestaIaInvalidaException;
import com.devsenior.salon.ia.model.RespuestaIa;
import com.devsenior.salon.ia.service.AsistenteIa;
import com.devsenior.salon.ia.service.BibliotecaPrompts;
import com.devsenior.salon.ia.service.LectorJsonIa;
import com.devsenior.salon.ia.service.ServicioCreditosIa;
import com.devsenior.salon.salon.model.Salon;
import com.devsenior.salon.salon.repository.SalonRepository;
import com.devsenior.salon.servicios.model.Servicio;
import com.devsenior.salon.servicios.repository.ServicioRepository;
import com.fasterxml.jackson.databind.JsonNode;

@Service
public class ChatService {

    private static final String PROMPT_CHATBOT = "chatbot.txt";

    private static final String MENSAJE_SEGURO =
            "No puedo confirmar esa solicitud. "
                    + "Una persona del salón se pondrá en contacto con usted.";

    private static final List<String> TERMINOS_PROHIBIDOS =
            List.of(
                    "descuento",
                    "cupon",
                    "gratis",
                    "promocion",
                    "reembols");

    private static final DateTimeFormatter FORMATO_HORA =
            DateTimeFormatter.ofPattern("HH:mm");

    private static final Locale LOCALE_COLOMBIA =
            new Locale("es", "CO");

    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final ServicioCreditosIa servicioCreditosIa;
    private final BibliotecaPrompts bibliotecaPrompts;
    private final AsistenteIa asistenteIa;
    private final LectorJsonIa lectorJsonIa;
    private final SolicitudContactoService solicitudContactoService;

    public ChatService(
            SalonRepository salonRepository,
            ServicioRepository servicioRepository,
            ServicioCreditosIa servicioCreditosIa,
            BibliotecaPrompts bibliotecaPrompts,
            AsistenteIa asistenteIa,
            LectorJsonIa lectorJsonIa,
            SolicitudContactoService solicitudContactoService) {

        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.servicioCreditosIa = servicioCreditosIa;
        this.bibliotecaPrompts = bibliotecaPrompts;
        this.asistenteIa = asistenteIa;
        this.lectorJsonIa = lectorJsonIa;
        this.solicitudContactoService = solicitudContactoService;
    }

    public ChatResponse responder(
            String slug,
            ChatRequest request) {

        Salon salon = buscarSalon(slug);

        validarRequest(request);

        Long salonId = salon.getId();

        servicioCreditosIa.verificar(salonId);

        String horario = construirHorario(salon);
        String catalogo = construirCatalogo(salonId);
        String historialCompleto = construirHistorialCompleto(
                request.historial());

        String instrucciones =
                bibliotecaPrompts.cargarYReemplazar(
                        PROMPT_CHATBOT,
                        Map.of(
                                "salon", salon.getNombre(),
                                "direccion", salon.getDireccion(),
                                "horario", horario,
                                "catalogo", catalogo,
                                "cliente", request.clienteNombre()));

        RespuestaIa respuestaIa =
                asistenteIa.responder(
                        instrucciones,
                        historialCompleto);

        servicioCreditosIa.consumir(salonId);

        ResultadoChat resultado =
                leerResultadoIa(
                        respuestaIa.contenido());

        String mensajesCliente =
                construirMensajesCliente(
                        request.historial());

        if (contienePromesaProhibida(resultado.respuesta())) {

            SolicitudContacto solicitud =
                    solicitudContactoService.crear(
                            salon,
                            request.clienteNombre(),
                            request.clienteContacto(),
                            mensajesCliente,
                            MotivoSolicitud.REGLA_DE_SEGURIDAD);

            return new ChatResponse(
                    MENSAJE_SEGURO,
                    true,
                    solicitud.getId(),
                    respuestaIa.factura());
        }

        if (resultado.escalar()) {

            SolicitudContacto solicitud =
                    solicitudContactoService.crear(
                            salon,
                            request.clienteNombre(),
                            request.clienteContacto(),
                            mensajesCliente,
                            MotivoSolicitud.PEDIDO_POR_IA);

            return new ChatResponse(
                    resultado.respuesta(),
                    true,
                    solicitud.getId(),
                    respuestaIa.factura());
        }

        return new ChatResponse(
                resultado.respuesta(),
                false,
                null,
                respuestaIa.factura());
    }

    private Salon buscarSalon(
            String slug) {

        if (slug == null || slug.isBlank()) {
            throw new IllegalArgumentException(
                    "El slug del salón es obligatorio");
        }

        return salonRepository
                .findBySlug(slug.trim())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Salón no encontrado"));
    }

    private void validarRequest(
            ChatRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "La solicitud del chat es obligatoria");
        }

        if (request.historial() == null
                || request.historial().isEmpty()) {

            throw new IllegalArgumentException(
                    "El historial debe contener al menos un turno");
        }

        if (request.historial().size() > 20) {
            throw new IllegalArgumentException(
                    "El historial no puede superar 20 turnos");
        }
    }

    private String construirHorario(
            Salon salon) {

        String apertura =
                formatearHora(
                        salon.getHoraApertura());

        String cierre =
                formatearHora(
                        salon.getHoraCierre());

        return "Lunes a sábado, de "
                + apertura
                + " a "
                + cierre
                + ". Domingos cerrado.";
    }

    private String formatearHora(
            LocalTime hora) {

        if (hora == null) {
            throw new IllegalStateException(
                    "El salón no tiene el horario completo");
        }

        return hora.format(FORMATO_HORA);
    }

    private String construirCatalogo(
            Long salonId) {

        List<Servicio> servicios =
                servicioRepository
                        .findAllBySalonIdAndActivoTrue(
                                salonId);

        if (servicios.isEmpty()) {
            return "El salón no tiene servicios activos registrados.";
        }

        NumberFormat formatoPrecio =
                NumberFormat.getIntegerInstance(
                        LOCALE_COLOMBIA);

        return servicios
                .stream()
                .map(servicio ->
                        construirLineaServicio(
                                servicio,
                                formatoPrecio))
                .reduce(
                        (primera, siguiente) ->
                                primera + "\n" + siguiente)
                .orElse(
                        "El salón no tiene servicios activos registrados.");
    }

    private String construirLineaServicio(
            Servicio servicio,
            NumberFormat formatoPrecio) {

        return servicio.getNombre()
                + " - "
                + servicio.getDuracionMinutos()
                + " minutos - $"
                + formatoPrecio.format(
                servicio.getPrecio());
    }

    private String construirHistorialCompleto(
            List<TurnoChatRequest> historial) {

        StringBuilder contenido =
                new StringBuilder();

        for (TurnoChatRequest turno : historial) {

            validarTurno(turno);

            String autor =
                    turno.rol() == RolTurnoChat.CLIENTE
                            ? "Cliente"
                            : "Asistente";

            if (!contenido.isEmpty()) {
                contenido.append("\n");
            }

            contenido
                    .append(autor)
                    .append(": ")
                    .append(turno.texto().trim());
        }

        return contenido.toString();
    }

    private String construirMensajesCliente(
            List<TurnoChatRequest> historial) {

        StringBuilder mensajes =
                new StringBuilder();

        for (TurnoChatRequest turno : historial) {

            if (turno != null
                    && turno.rol() == RolTurnoChat.CLIENTE
                    && turno.texto() != null
                    && !turno.texto().isBlank()) {

                if (!mensajes.isEmpty()) {
                    mensajes.append("\n");
                }

                mensajes
                        .append("Cliente: ")
                        .append(turno.texto().trim());
            }
        }

        if (mensajes.isEmpty()) {
            throw new IllegalArgumentException(
                    "El historial debe incluir al menos un mensaje del cliente");
        }

        return mensajes.length() > 2000
                ? mensajes.substring(0, 2000)
                : mensajes.toString();
    }

    private void validarTurno(
            TurnoChatRequest turno) {

        if (turno == null) {
            throw new IllegalArgumentException(
                    "El historial contiene un turno inválido");
        }

        if (turno.rol() == null) {
            throw new IllegalArgumentException(
                    "El rol del turno es obligatorio");
        }

        if (turno.texto() == null
                || turno.texto().isBlank()) {

            throw new IllegalArgumentException(
                    "El texto del turno es obligatorio");
        }

        if (turno.texto().length() > 500) {
            throw new IllegalArgumentException(
                    "El texto del turno no puede superar 500 caracteres");
        }
    }

    private ResultadoChat leerResultadoIa(
            String contenido) {

        try {
            JsonNode objeto =
                    lectorJsonIa.leerObjeto(
                            contenido);

            lectorJsonIa.exigirClavesExactas(
                    objeto,
                    "respuesta",
                    "escalar");

            String respuesta =
                    lectorJsonIa.leerTextoObligatorio(
                            objeto,
                            "respuesta");

            boolean escalar =
                    lectorJsonIa.leerBooleanoObligatorio(
                            objeto,
                            "escalar");

            return new ResultadoChat(
                    respuesta,
                    escalar);

        } catch (IllegalStateException
                 | IllegalArgumentException exception) {

            throw new RespuestaIaInvalidaException(
                    "La IA devolvió una respuesta inválida",
                    exception);
        }
    }

    private boolean contienePromesaProhibida(
            String respuesta) {

        String normalizada =
                Normalizer.normalize(
                                respuesta,
                                Normalizer.Form.NFD)
                        .replaceAll("\\p{M}", "")
                        .toLowerCase(Locale.ROOT);

        return TERMINOS_PROHIBIDOS
                .stream()
                .anyMatch(normalizada::contains);
    }

    private record ResultadoChat(
            String respuesta,
            boolean escalar) {
    }
}