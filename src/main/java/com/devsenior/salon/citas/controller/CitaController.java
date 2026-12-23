package com.devsenior.salon.citas.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.salon.citas.dto.ActualizarEstadoCitaRequest;
import com.devsenior.salon.citas.dto.CitaResponse;
import com.devsenior.salon.citas.dto.CrearCitaRequest;
import com.devsenior.salon.citas.dto.RecordatorioResponse;
import com.devsenior.salon.citas.model.Cita;
import com.devsenior.salon.citas.model.DetalleCita;
import com.devsenior.salon.citas.service.CitaService;
import com.devsenior.salon.citas.service.RecordatorioService;
import com.devsenior.salon.security.UsuarioAutenticado;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/citas")
@SecurityRequirement(name = "bearerAuth")
@Tag(
        name = "6 Agenda",
        description = "Gestión de citas, estados, agenda y recordatorios"
)
public class CitaController {

    private final CitaService citaService;
    private final RecordatorioService recordatorioService;

    public CitaController(
            CitaService citaService,
            RecordatorioService recordatorioService) {

        this.citaService = citaService;
        this.recordatorioService = recordatorioService;
    }

    @PostMapping
    public ResponseEntity<CitaResponse> crear(
            @Valid
            @RequestBody
            CrearCitaRequest request,
            @AuthenticationPrincipal
            UsuarioAutenticado actor) {

        Cita cita =
                citaService.crearDesdeSalon(
                        request,
                        actor);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(toResponse(cita));
    }

    @GetMapping
    public List<CitaResponse> listar(
            @AuthenticationPrincipal
            UsuarioAutenticado actor) {

        return citaService
                .listar(actor)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @PatchMapping("/{id}/estado")
    public CitaResponse actualizarEstado(
            @PathVariable
            Long id,
            @Valid
            @RequestBody
            ActualizarEstadoCitaRequest request,
            @AuthenticationPrincipal
            UsuarioAutenticado actor) {

        Cita cita =
                citaService.actualizarEstado(
                        id,
                        request,
                        actor);

        return toResponse(cita);
    }

    @PostMapping("/{id}/recordatorio")
    public RecordatorioResponse generarRecordatorio(
            @PathVariable
            Long id,
            @AuthenticationPrincipal
            UsuarioAutenticado actor) {

        return recordatorioService.generar(
                id,
                actor);
    }

    private CitaResponse toResponse(
            Cita cita) {

        List<Long> serviciosIds =
                cita.getDetalles()
                        .stream()
                        .map(DetalleCita::getServicio)
                        .map(servicio -> servicio.getId())
                        .toList();

        List<String> serviciosNombres =
                cita.getDetalles()
                        .stream()
                        .map(DetalleCita::getServicio)
                        .map(servicio -> servicio.getNombre())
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