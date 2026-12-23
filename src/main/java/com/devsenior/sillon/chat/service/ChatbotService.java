package com.devsenior.sillon.chat.service;

import com.devsenior.sillon.chat.dto.RespuestaChat;
import com.devsenior.sillon.chat.dto.RolTurno;
import com.devsenior.sillon.chat.dto.SolicitudChat;
import com.devsenior.sillon.chat.dto.TurnoChat;
import com.devsenior.sillon.chat.model.EstadoSolicitudContacto;
import com.devsenior.sillon.chat.model.MotivoEscalamiento;
import com.devsenior.sillon.chat.model.SolicitudContacto;
import com.devsenior.sillon.chat.repository.SolicitudContactoRepository;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.ia.AsistenteIA;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.LectorJsonIA;
import com.devsenior.sillon.ia.ServicioCreditosIA;
import com.devsenior.sillon.ia.dto.FacturaIA;
import com.devsenior.sillon.ia.dto.RespuestaIA;
import com.devsenior.sillon.ia.excepcion.RespuestaIaInvalidaException;
import com.devsenior.sillon.publico.service.CatalogoService;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Orquesta las conversaciones públicas del chatbot aplicando el orden de la Fase 7,
 * el conocimiento real del salón y la regla anti-promesas en Java.
 */
@Service
public class ChatbotService {

    private static final String NOMBRE_PROMPT = "chatbot";
    private static final int MAXIMO_CARACTERES_MENSAJES_SOLICITUD = 2000;

    static final String MENSAJE_SEGURO_ANTI_PROMESAS =
            "No puedo gestionar solicitudes especiales ni ajustes de precio por este medio. "
                    + "Un miembro de nuestro equipo se pondrá en contacto con usted para atender su consulta.";

    private static final List<String> PALABRAS_PROHIBIDAS = List.of(
            "descuento",
            "cupón",
            "cupon",
            "gratis",
            "promoción",
            "promocion",
            "reembols"
    );

    private final SalonRepository salonRepository;
    private final CatalogoService catalogoService;
    private final ServicioCreditosIA servicioCreditosIA;
    private final BibliotecaPrompts bibliotecaPrompts;
    private final AsistenteIA asistenteIA;
    private final LectorJsonIA lectorJsonIA;
    private final SolicitudContactoRepository solicitudContactoRepository;
    private final Clock clock;

    public ChatbotService(
            SalonRepository salonRepository,
            CatalogoService catalogoService,
            ServicioCreditosIA servicioCreditosIA,
            BibliotecaPrompts bibliotecaPrompts,
            AsistenteIA asistenteIA,
            LectorJsonIA lectorJsonIA,
            SolicitudContactoRepository solicitudContactoRepository,
            Clock clock
    ) {
        this.salonRepository = salonRepository;
        this.catalogoService = catalogoService;
        this.servicioCreditosIA = servicioCreditosIA;
        this.bibliotecaPrompts = bibliotecaPrompts;
        this.asistenteIA = asistenteIA;
        this.lectorJsonIA = lectorJsonIA;
        this.solicitudContactoRepository = solicitudContactoRepository;
        this.clock = clock;
    }

    /**
     * Procesa una conversación pública para un salón sin envolver la llamada HTTP a IA en una transacción.
     */
    public RespuestaChat responder(String slug, SolicitudChat solicitud) {
        // 1. Validar dominio (404 si el salón no existe).
        Salon salon = salonRepository.findBySlug(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));

        // 2. Verificar créditos antes de llamar a la IA (402 si no hay saldo).
        servicioCreditosIA.verificar(salon.getId());

        // 3. Armar conocimiento real, cargar prompt y llamar a la IA con el historial separado en mensaje de usuario.
        String horario = catalogoService.formatearHorario(salon.getConfiguracion());
        String catalogo = catalogoService.formatearCatalogo(salon.getId());
        String instrucciones = bibliotecaPrompts.cargar(NOMBRE_PROMPT, Map.of(
                "salon", salon.getNombre(),
                "direccion", formatearDireccion(salon),
                "horario", horario,
                "catalogo", catalogo,
                "cliente", solicitud.clienteNombre().trim()
        ));
        String mensajeUsuario = formatearHistorial(solicitud.historial());
        RespuestaIA respuestaIa = asistenteIA.completar(instrucciones, mensajeUsuario);

        // 4. Consumir 1 crédito solo cuando la IA ya respondió.
        servicioCreditosIA.consumir(salon.getId());

        // 5. Leer y validar el JSON (502 si es inválido o incompleto).
        RespuestaChatbotIA salidaIa = lectorJsonIA.leer(respuestaIa, RespuestaChatbotIA.class);
        validarSalidaIa(salidaIa);

        // 6. Aplicar regla anti-promesas, escalar si corresponde y responder.
        String respuestaLimpia = salidaIa.respuesta().trim();
        boolean infringeAntiPromesas = contienePromesaProhibida(respuestaLimpia);

        String respuestaFinal = infringeAntiPromesas ? MENSAJE_SEGURO_ANTI_PROMESAS : respuestaLimpia;
        boolean escalado = infringeAntiPromesas || Boolean.TRUE.equals(salidaIa.escalar());

        Long solicitudId = null;
        if (escalado) {
            MotivoEscalamiento motivo = infringeAntiPromesas
                    ? MotivoEscalamiento.REGLA_DE_SEGURIDAD
                    : MotivoEscalamiento.PEDIDO_POR_IA;
            solicitudId = guardarSolicitud(salon, solicitud, motivo);
        }

        return new RespuestaChat(
                respuestaFinal,
                escalado,
                solicitudId,
                FacturaIA.de(respuestaIa)
        );
    }

    private void validarSalidaIa(RespuestaChatbotIA salidaIa) {
        if (salidaIa == null
                || salidaIa.respuesta() == null
                || salidaIa.respuesta().isBlank()
                || salidaIa.escalar() == null) {
            throw new RespuestaIaInvalidaException("La IA devolvió una respuesta de chatbot inválida o incompleta.");
        }
    }

    private boolean contienePromesaProhibida(String texto) {
        String normalizado = texto.toLowerCase(Locale.ROOT);
        return PALABRAS_PROHIBIDAS.stream().anyMatch(normalizado::contains);
    }

    private String formatearHistorial(List<TurnoChat> historial) {
        return historial.stream()
                .map(turno -> turno.rol().getEtiqueta() + ": " + turno.texto().trim())
                .collect(Collectors.joining("\n"));
    }

    private String formatearDireccion(Salon salon) {
        if (salon.getCiudad() == null || salon.getCiudad().isBlank()) {
            return salon.getDireccion();
        }
        return salon.getDireccion() + ", " + salon.getCiudad();
    }

    private Long guardarSolicitud(Salon salon, SolicitudChat solicitud, MotivoEscalamiento motivo) {
        SolicitudContacto contacto = new SolicitudContacto();
        contacto.setSalon(salon);
        contacto.setClienteNombre(solicitud.clienteNombre().trim());
        contacto.setClienteContacto(solicitud.clienteContacto().trim());
        contacto.setMensajes(extraerMensajesCliente(solicitud.historial()));
        contacto.setMotivo(motivo);
        contacto.setEstado(EstadoSolicitudContacto.PENDIENTE);
        contacto.setFechaCreacion(LocalDateTime.now(clock));

        return solicitudContactoRepository.save(contacto).getId();
    }

    private String extraerMensajesCliente(List<TurnoChat> historial) {
        String mensajes = historial.stream()
                .filter(turno -> turno.rol() == RolTurno.CLIENTE)
                .map(turno -> turno.texto().trim())
                .collect(Collectors.joining("\n"));

        if (mensajes.length() > MAXIMO_CARACTERES_MENSAJES_SOLICITUD) {
            return mensajes.substring(0, MAXIMO_CARACTERES_MENSAJES_SOLICITUD);
        }
        return mensajes;
    }

    public record RespuestaChatbotIA(String respuesta, Boolean escalar) {
    }
}
