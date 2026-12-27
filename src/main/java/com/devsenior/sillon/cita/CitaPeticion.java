package com.devsenior.sillon.cita;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CitaPeticion(
        @NotBlank @Size(max = 100) String clienteNombre,
        @NotBlank @Size(min = 7, max = 30)
        @Pattern(regexp = "(?s)(?:\\D*\\d){7,}\\D*", message = "debe tener al menos 7 dígitos") String clienteTelefono,
        @NotNull Long servicioId,
        @NotNull Long estilistaId,
        // Estricto: una hora con zona ("...Z") se rechaza. Ignorar la zona correría la cita 5 horas
        @NotNull @JsonFormat(lenient = OptBoolean.FALSE) LocalDateTime inicio,
        @Size(max = 300) String nota) {
}
