package com.devsenior.sillon.publico;

import com.devsenior.sillon.cita.CitaService;
import com.devsenior.sillon.cita.dto.CitaRequest;
import com.devsenior.sillon.cita.dto.CitaResponse;

import com.devsenior.sillon.chat.ChatbotService;
import com.devsenior.sillon.chat.dto.ChatRequest;
import com.devsenior.sillon.chat.dto.ChatResponse;

import com.devsenior.sillon.publico.dto.CatalogoPublicoResponse;
import com.devsenior.sillon.publico.dto.DisponibilidadResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/publico/salones")
@Tag(name = "0 Público", description = "Catálogo, disponibilidad, reservas y chatbot del salón")
public class PublicoController {

    private final CatalogoService catalogoService;
    private final DisponibilidadService disponibilidadService;
    private final CitaService citaService;
    private final ChatbotService chatbotService;

    public PublicoController(
            CatalogoService catalogoService,
            DisponibilidadService disponibilidadService,
            CitaService citaService,
            ChatbotService chatbotService) {

        this.catalogoService = catalogoService;
        this.disponibilidadService = disponibilidadService;
        this.citaService = citaService;
        this.chatbotService = chatbotService;
    }

    // Consultar catálogo público

    @Operation(summary = "Consultar catálogo público", description = "Consulta el catálogo del salón identificado por su slug.")
    @GetMapping("/{slug}")
    public ResponseEntity<CatalogoPublicoResponse> obtenerCatalogo(
            @PathVariable String slug) {

        return ResponseEntity.ok(
                catalogoService.obtenerCatalogo(slug)
        );
    }

    // Consultar disponibilidad pública

    @Operation(summary = "Consultar disponibilidad", description = "Consulta los horarios disponibles para un servicio, estilista y fecha.")
    @GetMapping("/{slug}/disponibilidad")
    public ResponseEntity<DisponibilidadResponse> obtenerDisponibilidad(
            @PathVariable String slug,
            @RequestParam Long servicioId,
            @RequestParam Long estilistaId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha) {

        return ResponseEntity.ok(
                disponibilidadService.obtenerDisponibilidad(
                        slug,
                        servicioId,
                        estilistaId,
                        fecha
                )
        );
    }

    // Crear reserva pública

    @Operation(summary = "Crear reserva pública", description = "Registra una reserva en línea para el salón identificado por su slug.")
    @PostMapping("/{slug}/reservas")
    public ResponseEntity<CitaResponse> crearReserva(
            @PathVariable String slug,
            @Valid @RequestBody CitaRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(citaService.crearReserva(slug, request));
    }

    // Conversar con el chatbot del salón

    @Operation(summary = "Conversar con el chatbot", description = "Permite consultar información del salón y solicitar atención humana mediante el chatbot.")
    @PostMapping("/{slug}/chat")
    public ResponseEntity<ChatResponse> conversar(
            @PathVariable String slug,
            @Valid @RequestBody ChatRequest request) {

        return ResponseEntity.ok(
                chatbotService.conversar(slug, request)
        );
    }
}