package com.devsenior.sillon.chat;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.devsenior.sillon.compartido.PasarelaException;
import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.ia.AsistenteIa;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.Factura;
import com.devsenior.sillon.ia.LectorJson;
import com.devsenior.sillon.ia.RespuestaIa;
import com.devsenior.sillon.ia.ServicioCreditos;
import com.devsenior.sillon.publico.GestionPublica;
import com.devsenior.sillon.publico.SalonPublicoRespuesta;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepositorio;

@Service
public class GestionChat {

    private static final Locale CO = Locale.forLanguageTag("es-CO");
    private static final int MAXIMO_MENSAJES = 2000;
    static final String MENSAJE_SEGURO = "Gracias por escribirnos. Una persona del salón le atenderá personalmente "
            + "muy pronto para resolver su consulta.";

    private final SalonRepositorio salones;
    private final GestionPublica catalogo;
    private final ServicioCreditos creditos;
    private final BibliotecaPrompts prompts;
    private final AsistenteIa asistente;
    private final LectorJson lector;
    private final ReglaAntiPromesas antiPromesas;
    private final GestionSolicitudes solicitudes;

    public GestionChat(SalonRepositorio salones, GestionPublica catalogo, ServicioCreditos creditos,
                       BibliotecaPrompts prompts, AsistenteIa asistente, LectorJson lector, ReglaAntiPromesas antiPromesas,
                       GestionSolicitudes solicitudes) {
        this.salones = salones;
        this.catalogo = catalogo;
        this.creditos = creditos;
        this.prompts = prompts;
        this.asistente = asistente;
        this.lector = lector;
        this.antiPromesas = antiPromesas;
        this.solicitudes = solicitudes;
    }

    public ChatRespuesta conversar(String slug, ChatSolicitud solicitud) {
        // 1. Lo que no depende de la IA: el salón existe (404) y su catálogo real
        Salon salon = salones.findBySlug(slug)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));
        SalonPublicoRespuesta publico = catalogo.obtenerSalon(slug);

        // 2. Créditos (402)
        creditos.verificar(salon.getId());

        // 3. Prompt (reglas) y conversación (texto del cliente, nunca dentro de las reglas)
        String instrucciones = prompts.cargar("chatbot", Map.of(
                "salon", salon.getNombre(),
                "direccion", salon.getDireccion() + ", " + salon.getCiudad(),
                "horario", publico.horario(),
                "catalogo", textoCatalogo(publico),
                "cliente", solicitud.clienteNombre()));
        RespuestaIa ia = asistente.generar(instrucciones, conversacion(solicitud.historial()));

        // 4. La IA ya respondió: se cobra el crédito
        creditos.consumir(salon.getId());

        // 5. Leer y validar el JSON (502)
        Map<String, Object> json = lector.leerObjeto(ia.texto());
        String respuesta = lector.texto(json, "respuesta");
        Boolean escalar = lector.booleano(json, "escalar");
        if (respuesta == null || respuesta.isBlank() || escalar == null) {
            throw new PasarelaException("La IA no devolvió una respuesta de chat válida");
        }

        // 6. Reglas de negocio en Java: anti-promesas primero, luego el pedido de la IA
        Long solicitudId = null;
        boolean escalado = escalar;
        String textoFinal = respuesta.trim();
        MotivoSolicitud motivo = null;

        if (antiPromesas.promete(textoFinal)) {
            textoFinal = MENSAJE_SEGURO;
            escalado = true;
            motivo = MotivoSolicitud.REGLA_DE_SEGURIDAD;
        } else if (escalado) {
            motivo = MotivoSolicitud.PEDIDO_POR_IA;
        }

        if (escalado) {
            solicitudId = solicitudes.crear(salon.getId(), solicitud.clienteNombre(), solicitud.clienteContacto(),
                    mensajesDelCliente(solicitud.historial()), motivo);
        }
        return new ChatRespuesta(textoFinal, escalado, solicitudId, Factura.de(ia));
    }

    private String textoCatalogo(SalonPublicoRespuesta publico) {
        if (publico.servicios().isEmpty()) {
            return "(El salón aún no tiene servicios publicados)";
        }
        NumberFormat pesos = NumberFormat.getIntegerInstance(CO);
        return publico.servicios().stream()
                .map(s -> "- " + s.nombre() + ": " + s.duracionMinutos() + " minutos, $" + pesos.format(s.precio()))
                .collect(Collectors.joining("\n"));
    }

    /** El modelo no recuerda: cada petición lleva todo el historial, una línea por turno. */
    private String conversacion(List<TurnoChat> historial) {
        return historial.stream()
                .map(t -> (t.rol() == RolChat.CLIENTE ? "Cliente: " : "Asistente: ") + t.texto().trim())
                .collect(Collectors.joining("\n"));
    }

    private String mensajesDelCliente(List<TurnoChat> historial) {
        String texto = historial.stream()
                .filter(t -> t.rol() == RolChat.CLIENTE)
                .map(t -> t.texto().trim())
                .collect(Collectors.joining("\n"));
        return texto.length() > MAXIMO_MENSAJES ? texto.substring(0, MAXIMO_MENSAJES) : texto;
    }
}
