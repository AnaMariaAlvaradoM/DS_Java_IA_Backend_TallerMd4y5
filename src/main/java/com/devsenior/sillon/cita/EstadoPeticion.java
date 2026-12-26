package com.devsenior.sillon.cita;

import jakarta.validation.constraints.NotNull;

public record EstadoPeticion(@NotNull EstadoCita estado) {
}
