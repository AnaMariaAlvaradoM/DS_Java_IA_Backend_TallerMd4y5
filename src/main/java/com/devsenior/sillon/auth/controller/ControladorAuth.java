package com.devsenior.sillon.auth.controller;

import com.devsenior.sillon.auth.dto.RespuestaAuth;
import com.devsenior.sillon.auth.dto.SolicitudLogin;
import com.devsenior.sillon.auth.dto.SolicitudRegistro;
import com.devsenior.sillon.auth.service.ServicioAuth;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints públicos de registro e inicio de sesión.
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "1 Autenticación", description = "Registro de salón y dueño e inicio de sesión")
public class ControladorAuth {

    private final ServicioAuth servicioAuth;

    public ControladorAuth(ServicioAuth servicioAuth) {
        this.servicioAuth = servicioAuth;
    }

    @PostMapping("/registro")
    public ResponseEntity<RespuestaAuth> registrar(@Valid @RequestBody SolicitudRegistro solicitud) {
        RespuestaAuth respuesta = servicioAuth.registrar(solicitud);
        return ResponseEntity.status(HttpStatus.CREATED).body(respuesta);
    }

    @PostMapping("/login")
    public ResponseEntity<RespuestaAuth> login(@Valid @RequestBody SolicitudLogin solicitud) {
        RespuestaAuth respuesta = servicioAuth.login(solicitud);
        return ResponseEntity.ok(respuesta);
    }
}
