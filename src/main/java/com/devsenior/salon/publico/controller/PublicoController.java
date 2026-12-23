package com.devsenior.salon.publico.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.salon.citas.dto.CitaResponse;
import com.devsenior.salon.citas.model.Cita;
import com.devsenior.salon.citas.model.DetalleCita;
import com.devsenior.salon.citas.service.CitaService;
import com.devsenior.salon.publico.dto.CatalogoPublicoResponse;
import com.devsenior.salon.publico.dto.DisponibilidadResponse;
import com.devsenior.salon.publico.dto.ReservaPublicaRequest;
import com.devsenior.salon.publico.service.PublicoService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/publico/salones/{slug}")
@Tag(
        name = "0 Público",
        description = "Catálogo, disponibilidad, reservas y chatbot público"
)
public class PublicoController {

    private final PublicoService publicoService;
    private final CitaService citaService;

    public PublicoController(
            PublicoService publicoService,
            CitaService citaService) {

        this.publicoService = publicoService;
        this.citaService = citaService;
    }

    @GetMapping
    public CatalogoPublicoResponse obtenerCatalogo(
            @PathVariable
            String slug) {

        return publicoService.obtenerCatalogo(
                slug);
    }

    @GetMapping("/disponibilidad")
    public DisponibilidadResponse obtenerDisponibilidad(
            @PathVariable
            String slug,
            @RequestParam
            Long servicioId,
            @RequestParam
            Long estilistaId,
            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate fecha) {

        return publicoService
                .obtenerDisponibilidad(
                        slug,
                        servicioId,
                        estilistaId,
                        fecha);
    }

    @PostMapping("/reservas")
    public ResponseEntity<CitaResponse> reservar(
            @PathVariable
            String slug,
            @Valid
            @RequestBody
            ReservaPublicaRequest request) {

        Cita cita =
                citaService.crearReservaPublica(
                        slug,
                        request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(toResponse(cita));
    }

    private CitaResponse toResponse(
            Cita cita) {

        List<Long> serviciosIds =
                cita.getDetalles()
                        .stream()
                        .map(DetalleCita::getServicio)
                        .map(servicio ->
                                servicio.getId())
                        .toList();

        List<String> serviciosNombres =
                cita.getDetalles()
                        .stream()
                        .map(DetalleCita::getServicio)
                        .map(servicio ->
                                servicio.getNombre())
                        .toList();

        String clienteNombre =
                formarNombreCompleto(
                        cita.getCliente().getNombre(),
                        cita.getCliente().getApellido());

        String estilistaNombre =
                formarNombreCompleto(
                        cita.getEstilista().getNombre(),
                        cita.getEstilista().getApellido());

        return new CitaResponse(
                cita.getId(),
                cita.getSalon().getId(),
                cita.getCliente().getId(),
                clienteNombre,
                cita.getCliente().getTelefono(),
                cita.getEstilista().getId(),
                estilistaNombre,
                serviciosIds,
                serviciosNombres,
                cita.getFecha(),
                cita.getHoraInicio(),
                cita.getHoraFin(),
                cita.getPrecioAcordado(),
                cita.getEstado(),
                cita.getOrigen(),
                cita.getNota(),
                cita.getFechaCreacion(),
                cita.getFechaActualizacion());
    }

    private String formarNombreCompleto(
            String nombre,
            String apellido) {

        if (apellido == null
                || apellido.isBlank()) {

            return nombre;
        }

        return nombre + " " + apellido;
    }
}