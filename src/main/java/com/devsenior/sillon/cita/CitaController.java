package com.devsenior.sillon.cita;

import com.devsenior.sillon.cita.dto.CambiarEstadoCitaRequest;
import com.devsenior.sillon.cita.dto.CitaRequest;
import com.devsenior.sillon.cita.dto.CitaResponse;
import com.devsenior.sillon.cita.dto.RecordatorioResponse;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import jakarta.validation.Valid;
import java.time.LocalDate;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints protegidos para agendar citas, consultar la agenda diaria, cambiar estados y generar recordatorios.
 */
@RestController
@RequestMapping("/api/citas")
public class CitaController {

    private final CitaService citaService;
    private final RecordatorioService recordatorioService;

    public CitaController(CitaService citaService, RecordatorioService recordatorioService) {
        this.citaService = citaService;
        this.recordatorioService = recordatorioService;
    }

    @PostMapping
    public ResponseEntity<CitaResponse> crear(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @Valid @RequestBody CitaRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(citaService.agendarDesdeSalon(principal.getSalonId(), request));
    }

    @GetMapping
    public ResponseEntity<List<CitaResponse>> listar(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @RequestParam(required = false) LocalDate fecha
    ) {
        return ResponseEntity.ok(citaService.listarPorDia(principal, fecha));
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<CitaResponse> cambiarEstado(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CambiarEstadoCitaRequest request
    ) {
        return ResponseEntity.ok(citaService.cambiarEstado(principal, id, request.estado()));
    }

    @PostMapping("/{id}/recordatorio")
    public ResponseEntity<RecordatorioResponse> generarRecordatorio(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(recordatorioService.generarRecordatorio(principal.getSalonId(), id));
    }
}
