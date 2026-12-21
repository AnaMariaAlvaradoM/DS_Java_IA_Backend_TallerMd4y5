package com.devsenior.salon.citas.dto;

import com.devsenior.salon.citas.model.EstadoCita;
import jakarta.validation.constraints.NotNull;

public class ActualizarEstadoCitaRequest {
    @NotNull
    private EstadoCita estado;

    public EstadoCita getEstado() { return estado; }
    public void setEstado(EstadoCita estado) { this.estado = estado; }
}
