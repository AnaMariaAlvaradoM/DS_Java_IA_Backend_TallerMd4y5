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

import com.devsenior.sillon.cita.CitaService;
import com.devsenior.sillon.cita.dto.CitaDTO;
import com.devsenior.sillon.cita.dto.CitaRequest;
import com.devsenior.sillon.cita.dto.DisponibilidadDTO;
import com.devsenior.sillon.publico.dto.SalonPublicoDTO;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * La cara pública del salón: sin token. El salón se identifica por su slug.
 */
@Tag(name = "0 Público")
@RestController
@RequestMapping("/api/publico/salones/{slug}")
public class PublicoController {

    private final CatalogoService catalogoService;
    private final CitaService citaService;

    public PublicoController(CatalogoService catalogoService, CitaService citaService) {
        this.catalogoService = catalogoService;
        this.citaService = citaService;
    }

    @GetMapping
    public SalonPublicoDTO catalogo(@PathVariable String slug) {
        return catalogoService.catalogo(slug);
    }

    @GetMapping("/disponibilidad")
    public DisponibilidadDTO disponibilidad(@PathVariable String slug, @RequestParam Long servicioId,
                                            @RequestParam Long estilistaId,
                                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        Long salonId = catalogoService.buscarPorSlug(slug).getId();
        return citaService.disponibilidad(salonId, servicioId, estilistaId, fecha);
    }

    @PostMapping("/reservas")
    @ResponseStatus(HttpStatus.CREATED)
    public CitaDTO reservar(@PathVariable String slug, @Valid @RequestBody CitaRequest request) {
        Long salonId = catalogoService.buscarPorSlug(slug).getId();
        return citaService.reservarEnLinea(salonId, request);
    }
}
