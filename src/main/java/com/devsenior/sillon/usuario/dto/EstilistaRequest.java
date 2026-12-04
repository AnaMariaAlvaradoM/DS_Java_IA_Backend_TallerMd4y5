package com.devsenior.sillon.usuario.dto;

import jakarta.validation.constraints.*;

import java.util.List;
import java.nio.charset.StandardCharsets;

import com.fasterxml.jackson.annotation.JsonIgnore;

public record EstilistaRequest(

        @NotBlank
        @Size(max = 100)
        String nombre,

        @NotBlank
        @Email
        String email,

        @NotBlank
        @Size(min = 8, max = 72)
        String password,

        @NotEmpty
        List<@NotNull @Positive Long> servicioIds

) {

    @AssertTrue(message = "La contraseña no debe superar los 72 bytes")
    @JsonIgnore
    public boolean isPasswordValida() {
        return password == null ||
                password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}