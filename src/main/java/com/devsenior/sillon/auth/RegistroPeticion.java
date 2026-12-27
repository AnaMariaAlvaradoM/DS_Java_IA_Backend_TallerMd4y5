package com.devsenior.sillon.auth;

import com.devsenior.sillon.usuario.Correo;
import com.devsenior.sillon.usuario.PasswordValida;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistroPeticion(
        @NotBlank @Size(max = 100) String salonNombre,
        @NotBlank @Size(max = 60) String ciudad,
        @NotBlank @Size(max = 150) String direccion,
        @NotBlank @Size(max = 30) String telefono,
        @NotBlank @Size(max = 100) String nombre,
        @NotBlank @Email @Size(max = 255) String email,
        @PasswordValida String password) {

    public RegistroPeticion {
        email = Correo.normalizar(email);
    }
}
