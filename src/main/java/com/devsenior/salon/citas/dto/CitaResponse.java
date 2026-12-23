package com.devsenior.salon.citas.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import com.devsenior.salon.citas.model.EstadoCita;
import com.devsenior.salon.citas.model.OrigenCita;
import com.fasterxml.jackson.annotation.JsonProperty;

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

    @JsonProperty("inicio")
    public LocalDateTime getInicio() {
        if (fecha == null || horaInicio == null) {
            return null;
        }

        return LocalDateTime.of(fecha, horaInicio);
    }

    @JsonProperty("fin")
    public LocalDateTime getFin() {
        if (fecha == null || horaFin == null) {
            return null;
        }

        return LocalDateTime.of(fecha, horaFin);
    }

    @JsonProperty("precio")
    public BigDecimal getPrecio() {
        return precioAcordado;
    }

    @JsonProperty("servicioId")
    public Long getServicioId() {
        if (serviciosIds == null || serviciosIds.isEmpty()) {
            return null;
        }

        return serviciosIds.getFirst();
    }

    @JsonProperty("servicioNombre")
    public String getServicioNombre() {
        if (serviciosNombres == null || serviciosNombres.isEmpty()) {
            return null;
        }

        return serviciosNombres.getFirst();
    }
}