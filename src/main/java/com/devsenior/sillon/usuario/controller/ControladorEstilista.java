package com.devsenior.sillon.usuario.controller;

import com.devsenior.sillon.compartido.configuracion.ConfiguracionOpenApi;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.usuario.dto.RespuestaEstilista;
import com.devsenior.sillon.usuario.dto.SolicitudEstilista;
import com.devsenior.sillon.usuario.service.EstilistaService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints para crear y consultar los estilistas del salón del dueño autenticado.
 */
@RestController
@RequestMapping("/api/estilistas")
@Tag(name = "4 Estilistas", description = "Gestión de estilistas del salón")
@SecurityRequirement(name = ConfiguracionOpenApi.ESQUEMA_BEARER)
public class ControladorEstilista {

    private final EstilistaService estilistaService;

    public ControladorEstilista(EstilistaService estilistaService) {
        this.estilistaService = estilistaService;
    }

    @PostMapping
    public ResponseEntity<RespuestaEstilista> crear(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @Valid @RequestBody SolicitudEstilista solicitud
    ) {
        RespuestaEstilista creado = estilistaService.crear(principal.getSalonId(), solicitud);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @GetMapping
    public ResponseEntity<List<RespuestaEstilista>> listar(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return ResponseEntity.ok(estilistaService.listar(principal.getSalonId()));
    }
}
