package com.devsenior.sillon.servicio.controller;

import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.servicio.dto.RespuestaServicio;
import com.devsenior.sillon.servicio.dto.SolicitudServicio;
import com.devsenior.sillon.servicio.service.ServicioService;
import jakarta.validation.Valid;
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

import java.util.List;

/**
 * Endpoints para consultar y administrar el catálogo de servicios del salón.
 */
@RestController
@RequestMapping("/api/servicios")
public class ControladorServicio {

    private final ServicioService servicioService;

    public ControladorServicio(ServicioService servicioService) {
        this.servicioService = servicioService;
    }

    @PostMapping
    public ResponseEntity<RespuestaServicio> crear(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @Valid @RequestBody SolicitudServicio solicitud
    ) {
        RespuestaServicio creado = servicioService.crear(principal.getSalonId(), solicitud);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @GetMapping
    public ResponseEntity<List<RespuestaServicio>> listar(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return ResponseEntity.ok(servicioService.listar(principal.getSalonId()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RespuestaServicio> actualizar(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody SolicitudServicio solicitud
    ) {
        return ResponseEntity.ok(servicioService.actualizar(principal.getSalonId(), id, solicitud));
    }
}
