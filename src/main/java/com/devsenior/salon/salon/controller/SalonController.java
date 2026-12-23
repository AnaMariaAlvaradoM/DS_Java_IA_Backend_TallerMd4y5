package com.devsenior.salon.salon.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.salon.salon.dto.ConfiguracionSalonRequest;
import com.devsenior.salon.salon.dto.SalonResponse;
import com.devsenior.salon.salon.service.SalonService;
import com.devsenior.salon.security.UsuarioAutenticado;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/salon")
@SecurityRequirement(name = "bearerAuth")
@Tag(
        name = "2 Mi salón",
        description = "Consulta y configuración del salón autenticado"
)
public class SalonController {

    private final SalonService salonService;

    public SalonController(
            SalonService salonService) {

        this.salonService = salonService;
    }

    @GetMapping
    public SalonResponse obtenerMiSalon(
            @AuthenticationPrincipal
            UsuarioAutenticado actor) {

        return salonService.obtenerMiSalon(
                actor.salonId());
    }

    @PutMapping("/configuracion")
    public SalonResponse actualizarConfiguracion(
            @Valid
            @RequestBody
            ConfiguracionSalonRequest request,
            @AuthenticationPrincipal
            UsuarioAutenticado actor) {

        return salonService.actualizarConfiguracion(
                actor.salonId(),
                request);
    }
}