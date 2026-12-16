package com.devsenior.sillon.servicio;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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
 * Catalogo de servicios del salon.
 * Crear y editar: solo DUENO.
 * Listar: DUENO y ESTILISTA.
 */
@RestController
@RequestMapping("/api/servicios")
@Tag(name = "3 Servicios")
@SecurityRequirement(name = ConfiguracionSwagger.ESQUEMA_SEGURIDAD)
public class ServicioControlador {

    private final ServicioServicio servicioServicio;

    public ServicioControlador(ServicioServicio servicioServicio) {
        this.servicioServicio = servicioServicio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear un nuevo servicio en el catálogo del salón (DUENO)")
    public ServicioRespuesta crear(
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal principal,
            @Valid @RequestBody ServicioCreacionPeticion peticion) {
        return servicioServicio.crear(principal.getSalonId(), peticion);
    }

    @GetMapping
    @Operation(summary = "Listar los servicios del salón (DUENO y ESTILISTA)")
    public List<ServicioRespuesta> listar(
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal principal) {
        return servicioServicio.listar(principal.getSalonId());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar un servicio existente del salón (DUENO)")
    public ServicioRespuesta actualizar(
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody ServicioCreacionPeticion peticion) {
        return servicioServicio.actualizar(principal.getSalonId(), id, peticion);
    }
}
