package com.devsenior.sillon.auth;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthControlador {

    private final AuthServicio servicio;

    public AuthControlador(AuthServicio servicio) {
        this.servicio = servicio;
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthRespuesta registro(@Valid @RequestBody RegistroSolicitud solicitud) {
        return servicio.registrar(solicitud);
    }

    @PostMapping("/login")
    public AuthRespuesta login(@Valid @RequestBody LoginSolicitud solicitud) {
        return servicio.iniciarSesion(solicitud);
    }
}
