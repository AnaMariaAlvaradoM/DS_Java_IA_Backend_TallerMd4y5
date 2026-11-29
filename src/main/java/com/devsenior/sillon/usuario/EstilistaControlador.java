package com.devsenior.sillon.usuario;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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
 * Gestion de estilistas del salon (solo DUENO).
 * El salonId sale del usuario autenticado.
 */
@RestController
@RequestMapping("/api/estilistas")
@Tag(name = "4 Estilistas")
@SecurityRequirement(name = ConfiguracionSwagger.ESQUEMA_SEGURIDAD)
public class EstilistaControlador {

    private final EstilistaServicio estilistaServicio;

    public EstilistaControlador(EstilistaServicio estilistaServicio) {
        this.estilistaServicio = estilistaServicio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear un estilista con sus servicios asignados (DUENO)")
    public EstilistaRespuesta crear(
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal principal,
            @Valid @RequestBody EstilistaCreacionPeticion peticion) {
        return estilistaServicio.crear(principal.getSalonId(), peticion);
    }

    @GetMapping
    @Operation(summary = "Listar los estilistas del salón (DUENO)")
    public List<EstilistaRespuesta> listar(
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal principal) {
        return estilistaServicio.listar(principal.getSalonId());
    }
}
