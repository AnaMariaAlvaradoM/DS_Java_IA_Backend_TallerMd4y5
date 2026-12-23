package com.devsenior.sillon.cita.controller;

import com.devsenior.sillon.cita.dto.RespuestaCita;
import com.devsenior.sillon.cita.dto.RespuestaRecordatorio;
import com.devsenior.sillon.cita.dto.SolicitudCambioEstado;
import com.devsenior.sillon.cita.dto.SolicitudCita;
import com.devsenior.sillon.cita.service.CitaService;
import com.devsenior.sillon.cita.service.RecordatorioService;
import com.devsenior.sillon.compartido.configuracion.ConfiguracionOpenApi;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/citas")
@Tag(name = "6 Agenda", description = "Gestión de citas y cambios de estado")
@SecurityRequirement(name = ConfiguracionOpenApi.ESQUEMA_BEARER)
public class ControladorCita {

    private final CitaService citaService;
    private final RecordatorioService recordatorioService;

    public ControladorCita(CitaService citaService, RecordatorioService recordatorioService) {
        this.citaService = citaService;
        this.recordatorioService = recordatorioService;
    }

    @PostMapping
    public ResponseEntity<RespuestaCita> crear(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @Valid @RequestBody SolicitudCita solicitud
    ) {
        RespuestaCita creada = citaService.crearCitaSalon(principal.getSalonId(), solicitud);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @GetMapping
    public ResponseEntity<List<RespuestaCita>> listar(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha
    ) {
        List<RespuestaCita> citas = citaService.listarPorDia(
                principal.getSalonId(),
                principal.getId(),
                principal.getRol(),
                fecha
        );
        return ResponseEntity.ok(citas);
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<RespuestaCita> cambiarEstado(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody SolicitudCambioEstado solicitud
    ) {
        RespuestaCita actualizada = citaService.cambiarEstado(
                principal.getSalonId(),
                id,
                principal.getId(),
                principal.getRol(),
                solicitud.estado()
        );
        return ResponseEntity.ok(actualizada);
    }

    @PostMapping("/{id}/recordatorio")
    public ResponseEntity<RespuestaRecordatorio> generarRecordatorio(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(recordatorioService.generarBorrador(principal.getSalonId(), id));
    }
}
