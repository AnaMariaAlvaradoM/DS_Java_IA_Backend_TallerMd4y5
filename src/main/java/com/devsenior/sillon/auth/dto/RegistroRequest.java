package com.devsenior.sillon.auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;

public record RegistroRequest(

        @NotBlank
        @Size(max = 100)
        String salonNombre,

        @NotBlank
        @Size(max = 60)
        String ciudad,

        @NotBlank
        @Size(max = 150)
        String direccion,

        @NotBlank
        @Size(max = 30)
        String telefono,

        @NotBlank
        @Size(max = 100)
        String nombre,

        @NotBlank
        @Email
        String email,

        @NotBlank
        @Size(min = 8, max = 72)
        String password

) {

        @AssertTrue(message = "La contraseña no debe superar los 72 bytes")
        @JsonIgnore
        public boolean isPasswordValida() {
                return password == null ||
                        password.getBytes(StandardCharsets.UTF_8).length <= 72;
        }
}