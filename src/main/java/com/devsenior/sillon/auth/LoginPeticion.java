package com.devsenior.sillon.auth;

import com.devsenior.sillon.usuario.Correo;

import jakarta.validation.constraints.NotBlank;

public record LoginPeticion(@NotBlank String email, @NotBlank String password) {

    public LoginPeticion {
        email = Correo.normalizar(email);
    }
}
