package com.devsenior.salon.servicios.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.salon.security.UsuarioAutenticado;
import com.devsenior.salon.servicios.dto.CrearServicioRequest;
import com.devsenior.salon.servicios.dto.ServicioResponse;
import com.devsenior.salon.servicios.service.ServiciosService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/servicios")
@SecurityRequirement(name = "bearerAuth")
@Tag(
        name = "3 Servicios",
        description = "Gestión del catálogo de servicios del salón"
)
public class ServicioController {

    private final ServiciosService serviciosService;

    public ServicioController(
            ServiciosService serviciosService) {

        this.serviciosService =
                serviciosService;
    }

    @GetMapping
    public List<ServicioResponse> listar(
            @AuthenticationPrincipal
            UsuarioAutenticado actor) {

        return serviciosService
                .listarServicios(actor);
    }

    @PostMapping
    public ResponseEntity<ServicioResponse> crear(
            @Valid
            @RequestBody
            CrearServicioRequest request,
            @AuthenticationPrincipal
            UsuarioAutenticado actor) {

        ServicioResponse response =
                serviciosService.crearServicio(
                        request,
                        actor);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PutMapping("/{id}")
    public ServicioResponse actualizar(
            @PathVariable
            Long id,
            @Valid
            @RequestBody
            CrearServicioRequest request,
            @AuthenticationPrincipal
            UsuarioAutenticado actor) {

        return serviciosService
                .actualizarServicio(
                        id,
                        request,
                        actor);
    }
}