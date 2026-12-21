package com.devsenior.salon.citas.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import com.devsenior.salon.citas.model.EstadoCita;
import com.devsenior.salon.citas.model.OrigenCita;

public record CitaResponse(
        Long id,
        Long salonId,
        Long clienteId,
        String clienteNombre,
        String clienteTelefono,
        Long estilistaId,
        String estilistaNombre,
        List<Long> serviciosIds,
        List<String> serviciosNombres,
        LocalDate fecha,
        LocalTime horaInicio,
        LocalTime horaFin,
        BigDecimal precioAcordado,
        EstadoCita estado,
        OrigenCita origen,
        String nota,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaActualizacion
) {
}