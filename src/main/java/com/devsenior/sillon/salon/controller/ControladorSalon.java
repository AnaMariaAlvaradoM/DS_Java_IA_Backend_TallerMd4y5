package com.devsenior.sillon.salon.controller;

import com.devsenior.sillon.compartido.configuracion.ConfiguracionOpenApi;
import com.devsenior.sillon.salon.dto.RespuestaSalon;
import com.devsenior.sillon.salon.dto.SolicitudConfiguracionSalon;
import com.devsenior.sillon.salon.service.ServicioSalon;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints para que el dueño consulte y configure su propio salón.
 */
@RestController
@RequestMapping("/api/salon")
@Tag(name = "2 Mi salón", description = "Consulta y configuración del salón autenticado")
@SecurityRequirement(name = ConfiguracionOpenApi.ESQUEMA_BEARER)
public class ControladorSalon {

    private final ServicioSalon servicioSalon;

    public ControladorSalon(ServicioSalon servicioSalon) {
        this.servicioSalon = servicioSalon;
    }

    @GetMapping
    public ResponseEntity<RespuestaSalon> obtenerMiSalon(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return ResponseEntity.ok(servicioSalon.obtenerMiSalon(principal.getSalonId()));
    }

    @PutMapping("/configuracion")
    public ResponseEntity<RespuestaSalon> actualizarConfiguracion(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @Valid @RequestBody SolicitudConfiguracionSalon solicitud
    ) {
        return ResponseEntity.ok(servicioSalon.actualizarConfiguracion(principal.getSalonId(), solicitud));
    }
}
