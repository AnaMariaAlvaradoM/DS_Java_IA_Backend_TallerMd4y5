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

import com.devsenior.sillon.chat.ChatRespuesta;
import com.devsenior.sillon.chat.ChatSolicitud;
import com.devsenior.sillon.chat.GestionChat;
import com.devsenior.sillon.cita.CitaRespuesta;
import com.devsenior.sillon.cita.CitaSolicitud;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/publico/salones/{slug}")
public class PublicoControlador {

    private final GestionPublica gestion;
    private final GestionChat chat;

    public PublicoControlador(GestionPublica gestion, GestionChat chat) {
        this.gestion = gestion;
        this.chat = chat;
    }

    @GetMapping
    public SalonPublicoRespuesta salon(@PathVariable String slug) {
        return gestion.obtenerSalon(slug);
    }

    @GetMapping("/disponibilidad")
    public DisponibilidadRespuesta disponibilidad(@PathVariable String slug,
                                                  @RequestParam Long servicioId,
                                                  @RequestParam Long estilistaId,
                                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return gestion.disponibilidad(slug, servicioId, estilistaId, fecha);
    }

    @PostMapping("/reservas")
    @ResponseStatus(HttpStatus.CREATED)
    public CitaRespuesta reservar(@PathVariable String slug, @Valid @RequestBody CitaSolicitud solicitud) {
        return gestion.reservar(slug, solicitud);
    }

    @PostMapping("/chat")
    public ChatRespuesta chat(@PathVariable String slug, @Valid @RequestBody ChatSolicitud solicitud) {
        return chat.conversar(slug, solicitud);
    }
}