package com.devsenior.sillon.salon;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.compartido.ConfiguracionSwagger;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Mi salon (solo DUENO, regla en ConfiguracionSeguridad). El salonId sale del usuario autenticado. */
@RestController
@RequestMapping("/api/salon")
@Tag(name = "2 Mi salón")
@SecurityRequirement(name = ConfiguracionSwagger.ESQUEMA_SEGURIDAD)
public class SalonControlador {

    private final SalonServicio salonServicio;

    public SalonControlador(SalonServicio salonServicio) {
        this.salonServicio = salonServicio;
    }

    @GetMapping
    @Operation(summary = "Consultar la información, plan, créditos y configuración de mi salón (DUENO)")
    public SalonRespuesta obtener(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal usuario) {
        return salonServicio.obtener(usuario.getSalonId());
    }

    @PutMapping("/configuracion")
    @Operation(summary = "Actualizar el horario e intervalo de atención de mi salón (DUENO)")
    public SalonRespuesta actualizarConfiguracion(
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal usuario,
            @Valid @RequestBody ConfiguracionPeticion peticion) {
        return salonServicio.actualizarConfiguracion(usuario.getSalonId(), peticion);
    }
}
