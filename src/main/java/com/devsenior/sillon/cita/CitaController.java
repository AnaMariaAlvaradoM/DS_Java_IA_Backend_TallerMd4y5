package com.devsenior.sillon.cita;

import com.devsenior.sillon.cita.dto.CitaRequest;
import com.devsenior.sillon.cita.dto.CitaResponse;
import com.devsenior.sillon.cita.dto.EstadoCitaRequest;
import com.devsenior.sillon.cita.dto.RecordatorioResponse;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/citas")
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
    public ResponseEntity<CitaResponse> crearCita(
            @AuthenticationPrincipal UsuarioPrincipal usuario,
            @Valid @RequestBody CitaRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(citaService.crearCita(
                        usuario.getSalonId(),
                        request
                ));
    }

    @GetMapping
    public ResponseEntity<List<CitaResponse>> listarCitas(

            @AuthenticationPrincipal UsuarioPrincipal usuario,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha) {

        return ResponseEntity.ok(
                citaService.listarCitas(
                        usuario.getSalonId(),
                        usuario.getId(),
                        usuario.getRol(),
                        fecha
                )
        );
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<CitaResponse> cambiarEstado(

            @AuthenticationPrincipal UsuarioPrincipal usuario,

            @PathVariable Long id,

            @Valid @RequestBody EstadoCitaRequest request) {

        return ResponseEntity.ok(
                citaService.cambiarEstado(
                        usuario.getSalonId(),
                        usuario.getId(),
                        usuario.getRol(),
                        id,
                        request.estado()
                )
        );
    }

    @PostMapping("/{id}/recordatorio")
    public ResponseEntity<RecordatorioResponse> generarRecordatorio(

            @AuthenticationPrincipal UsuarioPrincipal usuario,

            @PathVariable Long id) {

        return ResponseEntity.ok(
                recordatorioService.generar(
                        usuario.getSalonId(),
                        id
                )
        );
    }
}