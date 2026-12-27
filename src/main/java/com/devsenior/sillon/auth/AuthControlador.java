package com.devsenior.sillon.auth;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "1 Autenticación")
@RestController
@RequestMapping("/api/auth")
public class AuthControlador {

    private final RegistroServicio registroServicio;
    private final AuthServicio authServicio;

    public AuthControlador(RegistroServicio registroServicio, AuthServicio authServicio) {
        this.registroServicio = registroServicio;
        this.authServicio = authServicio;
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthRespuesta registrar(@Valid @RequestBody RegistroPeticion peticion) {
        return registroServicio.registrar(peticion);
    }

    @PostMapping("/login")
    public AuthRespuesta iniciarSesion(@Valid @RequestBody LoginPeticion peticion) {
        return authServicio.iniciarSesion(peticion);
    }
}
