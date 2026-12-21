package com.devsenior.salon.citas.dto;

public record DatosRecordatorioCita(
        Long citaId,
        Long salonId,
        String salonNombre,
        String clienteNombre,
        String clienteTelefono,
        String datos
) {
}