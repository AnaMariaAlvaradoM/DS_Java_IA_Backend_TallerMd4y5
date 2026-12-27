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

import com.devsenior.sillon.cita.CitaPeticion;
import com.devsenior.sillon.cita.CitaRespuesta;
import com.devsenior.sillon.cita.CitaServicio;
import com.devsenior.sillon.cita.DisponibilidadRespuesta;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Rutas sin inicio de sesión: el salón se ubica por su slug. */
@Tag(name = "0 Público")
@RestController
@RequestMapping("/api/publico/salones/{slug}")
public class PublicoControlador {

    private final CatalogoPublicoServicio catalogoPublicoServicio;
    private final CitaServicio citaServicio;

    public PublicoControlador(CatalogoPublicoServicio catalogoPublicoServicio, CitaServicio citaServicio) {
        this.catalogoPublicoServicio = catalogoPublicoServicio;
        this.citaServicio = citaServicio;
    }

    @GetMapping
    public SalonPublicoRespuesta ver(@PathVariable("slug") String slug) {
        return catalogoPublicoServicio.ver(slug);
    }

    @GetMapping("/disponibilidad")
    public DisponibilidadRespuesta disponibilidad(@PathVariable("slug") String slug,
            @RequestParam("servicioId") Long servicioId, @RequestParam("estilistaId") Long estilistaId,
            @RequestParam("fecha") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return citaServicio.disponibilidad(slug, servicioId, estilistaId, fecha);
    }

    @PostMapping("/reservas")
    @ResponseStatus(HttpStatus.CREATED)
    public CitaRespuesta reservar(@PathVariable("slug") String slug, @Valid @RequestBody CitaPeticion peticion) {
        return citaServicio.reservarEnLinea(slug, peticion);
    }
}
