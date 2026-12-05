package com.devsenior.sillon.publico.controller;

import com.devsenior.sillon.chat.dto.RespuestaChat;
import com.devsenior.sillon.chat.dto.SolicitudChat;
import com.devsenior.sillon.chat.service.ChatbotService;
import com.devsenior.sillon.cita.dto.RespuestaCita;
import com.devsenior.sillon.cita.dto.SolicitudCita;
import com.devsenior.sillon.cita.service.CitaService;
import com.devsenior.sillon.publico.dto.RespuestaCatalogoPublico;
import com.devsenior.sillon.publico.dto.RespuestaDisponibilidad;
import com.devsenior.sillon.publico.service.CatalogoService;
import com.devsenior.sillon.publico.service.DisponibilidadService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * Endpoints públicos por slug para catálogo, disponibilidad y reservas en línea.
 */
@RestController
@RequestMapping("/api/publico/salones")
@Tag(name = "0 Público", description = "Catálogo público, disponibilidad, reservas en línea y chatbot")
public class ControladorPublico {

    private final CatalogoService catalogoService;
    private final DisponibilidadService disponibilidadService;
    private final CitaService citaService;
    private final ChatbotService chatbotService;

    public ControladorPublico(
            CatalogoService catalogoService,
            DisponibilidadService disponibilidadService,
            CitaService citaService,
            ChatbotService chatbotService
    ) {
        this.catalogoService = catalogoService;
        this.disponibilidadService = disponibilidadService;
        this.citaService = citaService;
        this.chatbotService = chatbotService;
    }

    @GetMapping("/{slug}")
    public ResponseEntity<RespuestaCatalogoPublico> obtenerCatalogo(@PathVariable String slug) {
        return ResponseEntity.ok(catalogoService.obtenerPorSlug(slug));
    }

    @GetMapping("/{slug}/disponibilidad")
    public ResponseEntity<RespuestaDisponibilidad> consultarDisponibilidad(
            @PathVariable String slug,
            @RequestParam Long servicioId,
            @RequestParam Long estilistaId,
            @RequestParam LocalDate fecha
    ) {
        return ResponseEntity.ok(disponibilidadService.consultar(slug, servicioId, estilistaId, fecha));
    }

    @PostMapping("/{slug}/reservas")
    public ResponseEntity<RespuestaCita> reservarEnLinea(
            @PathVariable String slug,
            @Valid @RequestBody SolicitudCita solicitud
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(citaService.reservarEnLineaPorSlug(slug, solicitud));
    }

    @PostMapping("/{slug}/chat")
    public ResponseEntity<RespuestaChat> conversarConChatbot(
            @PathVariable String slug,
            @Valid @RequestBody SolicitudChat solicitud
    ) {
        return ResponseEntity.ok(chatbotService.responder(slug, solicitud));
    }
}
