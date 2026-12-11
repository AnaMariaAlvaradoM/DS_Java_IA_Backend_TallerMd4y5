package com.devsenior.sillon.servicio;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.servicio.dto.ServicioRequest;
import com.devsenior.sillon.servicio.dto.ServicioResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/servicios")
@Tag(name = "3 Servicios")
@SecurityRequirement(name = "bearerAuth")
public class ServicioController {

    private final ServicioService servicioService;

    public ServicioController(ServicioService servicioService) {
        this.servicioService = servicioService;
    }

    @Operation(summary = "Crear servicio")
    @PostMapping
    public ResponseEntity<ServicioResponse> crearServicio(
            @AuthenticationPrincipal UsuarioPrincipal usuario,
            @Valid @RequestBody ServicioRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(servicioService.crearServicio(
                        usuario.getSalonId(), request));
    }

    @Operation(summary = "Listar servicios")
    @GetMapping
    public ResponseEntity<List<ServicioResponse>> listarServicios(
            @AuthenticationPrincipal UsuarioPrincipal usuario) {

        return ResponseEntity.ok(
                servicioService.listarServicios(usuario.getSalonId())
        );
    }

    @Operation(summary = "Actualizar servicio")
    @PutMapping("/{id}")
    public ResponseEntity<ServicioResponse> actualizarServicio(
            @AuthenticationPrincipal UsuarioPrincipal usuario,
            @PathVariable Long id,
            @Valid @RequestBody ServicioRequest request) {

        return ResponseEntity.ok(
                servicioService.actualizarServicio(
                        usuario.getSalonId(), id, request)
        );
    }
}