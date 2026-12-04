package com.devsenior.sillon.publico;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.chat.ChatPeticion;
import com.devsenior.sillon.chat.ChatRespuesta;
import com.devsenior.sillon.chat.ChatServicio;
import com.devsenior.sillon.cita.CitaCreacionPeticion;
import com.devsenior.sillon.cita.CitaRespuesta;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Endpoints publicos del salon (sin autenticacion requerida):
 * - GET /api/publico/salones/{slug}: catalogo de servicios y estilistas.
 * - GET /api/publico/salones/{slug}/disponibilidad: horarios libres para un servicio y estilista.
 * - POST /api/publico/salones/{slug}/reservas: reserva en linea (nace PENDIENTE y EN_LINEA).
 * - POST /api/publico/salones/{slug}/chat: chatbot del salon con IA y escalamiento.
 */
@RestController
@RequestMapping("/api/publico/salones/{slug}")
@Tag(name = "0 Público")
public class PublicoControlador {

    private final PublicoServicio publicoServicio;
    private final ChatServicio chatServicio;

    public PublicoControlador(PublicoServicio publicoServicio, ChatServicio chatServicio) {
        this.publicoServicio = publicoServicio;
        this.chatServicio = chatServicio;
    }

    @GetMapping
    @Operation(summary = "Consultar catálogo público del salón por su slug")
    public CatalogoPublicoRespuesta obtenerCatalogo(@PathVariable String slug) {
        return publicoServicio.obtenerCatalogo(slug);
    }

    @GetMapping("/disponibilidad")
    @Operation(summary = "Consultar horarios libres de un estilista para un servicio y fecha")
    public DisponibilidadRespuesta consultarDisponibilidad(
            @PathVariable String slug,
            @RequestParam Long servicioId,
            @RequestParam Long estilistaId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return publicoServicio.consultarDisponibilidad(slug, servicioId, estilistaId, fecha);
    }

    @PostMapping("/reservas")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear reserva en línea sin iniciar sesión (estado PENDIENTE)")
    public CitaRespuesta reservar(
            @PathVariable String slug,
            @Valid @RequestBody CitaCreacionPeticion peticion) {
        return publicoServicio.reservarEnLinea(slug, peticion);
    }

    @PostMapping("/chat")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Conversar con el chatbot público del salón")
    public ChatRespuesta chatear(
            @PathVariable String slug,
            @Valid @RequestBody ChatPeticion peticion) {
        return chatServicio.procesarChat(slug, peticion);
    }
}
