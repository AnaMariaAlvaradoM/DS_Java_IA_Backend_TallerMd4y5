package com.devsenior.sillon.salon;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.devsenior.sillon.salon.dto.SalonResponse;
import com.devsenior.sillon.salon.dto.ConfiguracionSalonRequest;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/salon")
@Tag(name = "2 Mi salón")
@SecurityRequirement(name = "bearerAuth")
public class SalonController {

    private final SalonService salonService;

    public SalonController(SalonService salonService) {
        this.salonService = salonService;
    }

    @Operation(summary = "Consultar mi salón")
    @GetMapping
    public ResponseEntity<SalonResponse> obtenerSalon(
            @AuthenticationPrincipal UsuarioPrincipal usuario) {

        return ResponseEntity.ok(
                salonService.obtenerSalon(usuario.getSalonId())
        );
    }

    @Operation(summary = "Actualizar configuración del salón")
    @PutMapping("/configuracion")
    public ResponseEntity<SalonResponse> actualizarConfiguracion(
            @AuthenticationPrincipal UsuarioPrincipal usuario,
            @Valid @RequestBody ConfiguracionSalonRequest request) {

        return ResponseEntity.ok(
                salonService.actualizarConfiguracion(
                        usuario.getSalonId(), request)
        );
    }
}