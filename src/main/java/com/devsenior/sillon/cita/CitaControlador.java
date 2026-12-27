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

import com.devsenior.sillon.compartido.SwaggerConfig;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "6 Agenda")
@SecurityRequirement(name = SwaggerConfig.TOKEN)
@RestController
@RequestMapping("/api/citas")
public class CitaControlador {

    private final CitaServicio citaServicio;
    private final RecordatorioServicio recordatorioServicio;

    public CitaControlador(CitaServicio citaServicio, RecordatorioServicio recordatorioServicio) {
        this.citaServicio = citaServicio;
        this.recordatorioServicio = recordatorioServicio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CitaRespuesta agendar(@AuthenticationPrincipal UsuarioPrincipal usuario,
            @Valid @RequestBody CitaPeticion peticion) {
        return citaServicio.agendarDesdeSalon(usuario.getSalonId(), peticion);
    }

    @GetMapping
    public List<CitaRespuesta> listar(@AuthenticationPrincipal UsuarioPrincipal usuario,
            @RequestParam(name = "fecha", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return citaServicio.listar(usuario, fecha);
    }

    @PatchMapping("/{id}/estado")
    public CitaRespuesta cambiarEstado(@AuthenticationPrincipal UsuarioPrincipal usuario,
            @PathVariable("id") Long id, @Valid @RequestBody EstadoPeticion peticion) {
        return citaServicio.cambiarEstado(usuario, id, peticion.estado());
    }

    /** Borrador de WhatsApp redactado por la IA. Gasta un crédito. */
    @PostMapping("/{id}/recordatorio")
    public RecordatorioRespuesta recordar(@AuthenticationPrincipal UsuarioPrincipal usuario,
            @PathVariable("id") Long id) {
        return recordatorioServicio.generar(usuario.getSalonId(), id);
    }
}
