package com.salonia.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record AvailabilityResponse(
        Long estilistaId,
        Long servicioId,
        LocalDate fecha,

        @JsonFormat(pattern = "HH:mm")
        @Schema(type = "array", example = "[\"08:00\", \"09:00\"]")
        List<LocalTime> horariosDisponibles
) {
}
