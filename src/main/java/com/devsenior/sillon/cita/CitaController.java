package com.devsenior.sillon.cita;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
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

import com.devsenior.sillon.cita.dto.CambioEstadoRequest;
import com.devsenior.sillon.cita.dto.CitaDTO;
import com.devsenior.sillon.cita.dto.CitaRequest;
import com.devsenior.sillon.cita.dto.RecordatorioDTO;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import jakarta.validation.Valid;

import com.devsenior.sillon.compartido.OpenApiConfig;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "6 Agenda")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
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
    @ResponseStatus(HttpStatus.CREATED)
    public CitaDTO crear(@AuthenticationPrincipal UsuarioPrincipal usuario, @Valid @RequestBody CitaRequest request) {
        return citaService.agendarDesdeSalon(usuario.getSalonId(), request);
    }

    /**
     * Citas del día ordenadas por hora. Si no llega la fecha, hoy (hora de Colombia). El estilista solo ve las suyas.
     */
    @GetMapping
    public List<CitaDTO> listar(@AuthenticationPrincipal UsuarioPrincipal usuario,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return citaService.listarDelDia(usuario, fecha);
    }

    @PatchMapping("/{id}/estado")
    public CitaDTO cambiarEstado(@AuthenticationPrincipal UsuarioPrincipal usuario, @PathVariable Long id,
                                 @Valid @RequestBody CambioEstadoRequest request) {
        return citaService.cambiarEstado(usuario, id, request.estado());
    }

    /**
     * Borrador de recordatorio para WhatsApp. Gasta un crédito de IA; una persona lo revisa antes de enviarlo.
     */
    @PostMapping("/{id}/recordatorio")
    public RecordatorioDTO recordatorio(@AuthenticationPrincipal UsuarioPrincipal usuario, @PathVariable Long id) {
        return recordatorioService.generar(usuario.getSalonId(), id);
    }
}
