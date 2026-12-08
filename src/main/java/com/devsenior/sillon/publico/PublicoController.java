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

import com.devsenior.sillon.cita.CitaRequest;
import com.devsenior.sillon.cita.CitaResponse;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/publico/salones")
@Tag(name = "0 Público")
public class PublicoController {

    private final PublicoService publicoService;

    public PublicoController(PublicoService publicoService) {
        this.publicoService = publicoService;
    }

    @GetMapping("/{slug}")
    public CatalogoSalonResponse catalogo(@PathVariable String slug) {
        return publicoService.catalogo(slug);
    }

    @GetMapping("/{slug}/disponibilidad")
    public DisponibilidadResponse disponibilidad(
            @PathVariable String slug,
            @RequestParam("servicioId") Long servicioId,
            @RequestParam("estilistaId") Long estilistaId,
            @RequestParam("fecha")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return publicoService.disponibilidad(slug, servicioId, estilistaId, fecha);
    }

    @PostMapping("/{slug}/reservas")
    @ResponseStatus(HttpStatus.CREATED)
    public CitaResponse reservar(@PathVariable String slug,
                                 @Valid @RequestBody CitaRequest request) {
        return publicoService.reservar(slug, request);
    }
}
