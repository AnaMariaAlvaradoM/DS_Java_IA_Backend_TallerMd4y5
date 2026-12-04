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

import com.devsenior.sillon.compartido.ConfiguracionSwagger;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Endpoints de la agenda de citas:
 * - POST /api/citas (solo DUENO): crea cita confirmada.
 * - GET /api/citas?fecha= (DUENO y ESTILISTA): lista citas del dia.
 * - PATCH /api/citas/{id}/estado (DUENO y ESTILISTA): actualiza estado de cita.
 * - POST /api/citas/{id}/recordatorio (solo DUENO): genera borrador de recordatorio con IA.
 */
@RestController
@RequestMapping("/api/citas")
@Tag(name = "6 Agenda")
@SecurityRequirement(name = ConfiguracionSwagger.ESQUEMA_SEGURIDAD)
public class CitaControlador {

    private final CitaServicio citaServicio;

    public CitaControlador(CitaServicio citaServicio) {
        this.citaServicio = citaServicio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Agendar una cita directamente desde el salón en estado CONFIRMADA (DUENO)")
    public CitaRespuesta crear(
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal usuario,
            @Valid @RequestBody CitaCreacionPeticion peticion) {
        return citaServicio.crearPorSalon(usuario.getSalonId(), peticion);
    }

    @GetMapping
    @Operation(summary = "Consultar la agenda de citas de un día (DUENO ve todas; ESTILISTA solo las suyas)")
    public List<CitaRespuesta> listar(
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal usuario,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return citaServicio.listarPorDia(usuario, fecha);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Cambiar el estado de una cita según las reglas de transición (DUENO y ESTILISTA)")
    public CitaRespuesta cambiarEstado(
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal usuario,
            @PathVariable Long id,
            @Valid @RequestBody CitaCambioEstadoPeticion peticion) {
        return citaServicio.cambiarEstado(usuario, id, peticion.estado());
    }

    @PostMapping("/{id}/recordatorio")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Generar borrador de recordatorio para WhatsApp con IA y datos verificados (DUENO)")
    public RecordatorioRespuesta generarRecordatorio(
            @PathVariable Long id,
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal usuario) {
        return citaServicio.generarRecordatorio(id, usuario.getSalonId());
    }
}
