package com.salonia.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public record OnlineBookingRequest(
        @NotNull(message = "El salón es obligatorio")
        Long salonId,

        @NotNull(message = "El estilista es obligatorio")
        Long estilistaId,

        @NotNull(message = "El servicio es obligatorio")
        Long servicioId,

        @NotNull(message = "La fecha es obligatoria")
        LocalDate fecha,

        @NotNull(message = "La hora de inicio es obligatoria")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm")
        @Schema(type = "string", format = "time", example = "08:00")
        LocalTime horaInicio,

        @NotBlank(message = "El nombre del cliente es obligatorio")
        String nombreCliente,

        @NotBlank(message = "El teléfono del cliente es obligatorio")
        String telefonoCliente,

        @NotBlank(message = "El email del cliente es obligatorio")
        @Email(message = "El email del cliente debe ser válido")
        String emailCliente
) {
}
