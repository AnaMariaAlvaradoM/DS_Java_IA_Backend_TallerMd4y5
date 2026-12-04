package com.devsenior.sillon.publico;

import com.devsenior.sillon.cita.dto.CitaRequest;
import com.devsenior.sillon.cita.dto.CitaResponse;
import com.devsenior.sillon.publico.dto.CatalogoPublicoResponse;
import com.devsenior.sillon.publico.dto.DisponibilidadResponse;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints públicos sin autenticación para catálogo, disponibilidad y reservas en línea.
 */
@RestController
@RequestMapping("/api/publico/salones/{slug}")
public class PublicoController {

    private final CatalogoService catalogoService;
    private final DisponibilidadService disponibilidadService;
    private final ReservaPublicaService reservaPublicaService;

    public PublicoController(
            CatalogoService catalogoService,
            DisponibilidadService disponibilidadService,
            ReservaPublicaService reservaPublicaService
    ) {
        this.catalogoService = catalogoService;
        this.disponibilidadService = disponibilidadService;
        this.reservaPublicaService = reservaPublicaService;
    }

    @GetMapping
    public ResponseEntity<CatalogoPublicoResponse> obtenerCatalogo(@PathVariable String slug) {
        return ResponseEntity.ok(catalogoService.obtenerCatalogoPorSlug(slug));
    }

    @GetMapping("/disponibilidad")
    public ResponseEntity<DisponibilidadResponse> consultarDisponibilidad(
            @PathVariable String slug,
            @RequestParam Long servicioId,
            @RequestParam Long estilistaId,
            @RequestParam LocalDate fecha
    ) {
        return ResponseEntity.ok(
                disponibilidadService.consultarDisponibilidad(slug, servicioId, estilistaId, fecha)
        );
    }

    @PostMapping("/reservas")
    public ResponseEntity<CitaResponse> reservar(
            @PathVariable String slug,
            @Valid @RequestBody CitaRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reservaPublicaService.reservarEnLinea(slug, request));
    }
}
