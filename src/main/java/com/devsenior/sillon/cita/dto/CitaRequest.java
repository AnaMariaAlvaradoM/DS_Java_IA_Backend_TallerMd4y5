package com.devsenior.sillon.cita.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public record CitaRequest(

        @NotBlank
        @Size(max = 100)
        String clienteNombre,

        @NotBlank
        @Size(min = 7, max = 30)
        @Pattern(regexp = ".*[0-9].*",
                message = "Debe contener números")
        String clienteTelefono,

        @NotNull
        @Positive
        Long servicioId,

        @NotNull
        @Positive
        Long estilistaId,

        @NotNull
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime inicio,

        @Size(max = 300)
        String nota

) {
}
