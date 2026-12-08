package com.devsenior.sillon.cita;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/citas")
@Tag(name = "6 Agenda")
@SecurityRequirement(name = "bearerAuth")
public class CitaController {

    private final CitaService citaService;
    private final RecordatorioService recordatorioService;

    public CitaController(CitaService citaService, RecordatorioService recordatorioService) {
        this.citaService = citaService;
        this.recordatorioService = recordatorioService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CitaResponse crear(@AuthenticationPrincipal UsuarioPrincipal principal,
                              @Valid @RequestBody CitaRequest request) {
        return citaService.agendarSalon(principal.getSalonId(), request);
    }

    @PostMapping("/{id}/recordatorio")
    public RecordatorioResponse generarRecordatorio(@AuthenticationPrincipal UsuarioPrincipal principal,
                                                    @PathVariable Long id) {
        return recordatorioService.generar(principal.getSalonId(), id);
    }

    @GetMapping
    public List<CitaResponse> listar(@AuthenticationPrincipal UsuarioPrincipal principal,
                                     @RequestParam(name = "fecha", required = false) LocalDate fecha) {
        return citaService.listar(principal.getSalonId(), principal.getId(), principal.getRol(), fecha);
    }

    @PatchMapping("/{id}/estado")
    public CitaResponse cambiarEstado(@AuthenticationPrincipal UsuarioPrincipal principal,
                                      @PathVariable Long id,
                                      @Valid @RequestBody EstadoCitaRequest request) {
        return citaService.cambiarEstado(principal.getSalonId(), principal.getId(), principal.getRol(),
                id, request);
    }
}
