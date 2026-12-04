package com.devsenior.sillon.chat;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.devsenior.sillon.compartido.PasarelaException;
import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.ia.AsistenteIa;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.CreditosIaServicio;
import com.devsenior.sillon.ia.LectorJson;
import com.devsenior.sillon.ia.RespuestaIa;
import com.devsenior.sillon.publico.PublicoServicio;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;

import tools.jackson.databind.JsonNode;

@Service
public class ChatServicio {

    private static final String MENSAJE_SEGURO = "Un miembro de nuestro equipo se comunicará con usted pronto para atender su solicitud personalmente.";

    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final SolicitudContactoRepository solicitudRepository;
    private final AsistenteIa asistenteIa;
    private final BibliotecaPrompts bibliotecaPrompts;
    private final LectorJson lectorJson;
    private final CreditosIaServicio creditosIaServicio;
    private final Clock reloj;

    public ChatServicio(SalonRepository salonRepository,
            ServicioRepository servicioRepository,
            SolicitudContactoRepository solicitudRepository,
            AsistenteIa asistenteIa,
            BibliotecaPrompts bibliotecaPrompts,
            LectorJson lectorJson,
            CreditosIaServicio creditosIaServicio,
            Clock reloj) {
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.solicitudRepository = solicitudRepository;
        this.asistenteIa = asistenteIa;
        this.bibliotecaPrompts = bibliotecaPrompts;
        this.lectorJson = lectorJson;
        this.creditosIaServicio = creditosIaServicio;
        this.reloj = reloj;
    }

    /**
     * Orden obligatorio en el chatbot del salón:
     * 1. Resolver salón por slug (404 si no existe).
     * 2. Verificar créditos (402 si tiene 0; no se llama a la IA).
     * 3. Cargar catálogo real y horario, poblar chatbot.txt y llamar a la IA fuera
     * de transacción.
     * 4. Consumir 1 crédito de forma atómica.
     * 5. Leer y validar el JSON (respuesta texto no vacío y escalar booleano; 502
     * si falla).
     * 6. Aplicar regla anti-promesas en Java.
     * 7. Si corresponde escalar, guardar SolicitudContacto y responder.
     */
    public ChatRespuesta procesarChat(String slug, ChatPeticion peticion) {
        Salon salon = salonRepository.findBySlug(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado con slug: " + slug));

        creditosIaServicio.verificarCreditos(salon);

        String horarioTexto = PublicoServicio.formatearHorario(salon.getConfiguracion());
        List<Servicio> serviciosActivos = servicioRepository.findBySalonIdAndActivoTrue(salon.getId());
        String catalogoTexto = PublicoServicio.formatearCatalogoTexto(serviciosActivos);
        String direccionTexto = formatearDireccion(salon.getDireccion(), salon.getCiudad());

        String instrucciones = bibliotecaPrompts.obtenerPrompt("chatbot", Map.of(
                "salon", salon.getNombre() != null ? salon.getNombre() : "",
                "direccion", direccionTexto,
                "horario", horarioTexto,
                "catalogo", catalogoTexto,
                "cliente", peticion.clienteNombre() != null ? peticion.clienteNombre() : ""));

        String historialTexto = armarHistorial(peticion.historial());

        RespuestaIa respuestaIa = asistenteIa.completar(instrucciones, historialTexto);

        creditosIaServicio.consumirCredito(salon.getId());

        JsonNode nodo = lectorJson.leerJson(respuestaIa.texto(), "respuesta", "escalar");
        JsonNode nodoRespuesta = nodo.get("respuesta");
        JsonNode nodoEscalar = nodo.get("escalar");

        if (!nodoRespuesta.isTextual()) {
            throw new PasarelaException("La clave 'respuesta' de la IA debe ser un texto válido.");
        }
        if (!nodoEscalar.isBoolean()) {
            throw new PasarelaException("La clave 'escalar' de la IA debe ser un valor booleano.");
        }

        String respuesta = nodoRespuesta.asString();
        boolean escalar = nodoEscalar.asBoolean();

        if (respuesta == null || respuesta.isBlank()) {
            throw new PasarelaException("La respuesta del chatbot no puede estar vacía.");
        }

        MotivoSolicitud motivo = null;
        if (contienePromesaProhibida(respuesta)) {
            respuesta = MENSAJE_SEGURO;
            escalar = true;
            motivo = MotivoSolicitud.REGLA_DE_SEGURIDAD;
        } else if (escalar) {
            motivo = MotivoSolicitud.PEDIDO_POR_IA;
        }

        Long solicitudId = null;
        if (escalar) {
            String mensajesCliente = extraerMensajesCliente(peticion.historial());

            SolicitudContacto solicitud = new SolicitudContacto();
            solicitud.setSalon(salon);
            solicitud.setClienteNombre(peticion.clienteNombre());
            solicitud.setClienteContacto(peticion.clienteContacto());
            solicitud.setMensajes(mensajesCliente);
            solicitud.setMotivo(motivo);
            solicitud.setEstado(EstadoSolicitud.PENDIENTE);
            solicitud.setFechaCreacion(LocalDateTime.now(reloj));

            SolicitudContacto guardada = solicitudRepository.save(solicitud);
            solicitudId = guardada.getId();
        }

        return new ChatRespuesta(
                respuesta,
                escalar,
                solicitudId,
                respuestaIa.factura());
    }

    public static boolean contienePromesaProhibida(String texto) {
        if (texto == null) {
            return false;
        }
        String t = texto.toLowerCase(Locale.ROOT);
        return t.contains("descuento")
                || t.contains("cupón")
                || t.contains("cupon")
                || t.contains("gratis")
                || t.contains("promoción")
                || t.contains("promocion")
                || t.contains("reembols");
    }

    private String formatearDireccion(String direccion, String ciudad) {
        String dir = direccion != null ? direccion.trim() : "";
        String ciu = ciudad != null ? ciudad.trim() : "";
        if (dir.isEmpty()) {
            return ciu;
        }
        return ciu.isEmpty() ? dir : dir + ", " + ciu;
    }

    private String armarHistorial(List<TurnoPeticion> historial) {
        return historial.stream()
                .map(t -> (t.rol() == RolTurno.CLIENTE ? "Cliente: " : "Asistente: ") + t.texto())
                .collect(Collectors.joining("\n"));
    }

    private String extraerMensajesCliente(List<TurnoPeticion> historial) {
        String mensajes = historial.stream()
                .filter(t -> t.rol() == RolTurno.CLIENTE)
                .map(TurnoPeticion::texto)
                .collect(Collectors.joining("\n"));

        if (mensajes.isBlank()) {
            mensajes = armarHistorial(historial);
        }

        if (mensajes.length() > 2000) {
            return mensajes.substring(0, 2000);
        }
        return mensajes;
    }
}
