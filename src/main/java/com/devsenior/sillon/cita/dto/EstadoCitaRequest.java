package com.devsenior.sillon.cita.dto;

import com.devsenior.sillon.cita.EstadoCita;
import jakarta.validation.constraints.NotNull;

public record EstadoCitaRequest(

        @NotNull
        EstadoCita estado

) {
}