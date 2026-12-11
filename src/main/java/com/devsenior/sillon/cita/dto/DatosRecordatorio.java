package com.devsenior.sillon.cita.dto;

public record DatosRecordatorio(
        Long citaId,
        String salon,
        String cliente,
        String telefonoCliente,
        String datos
) {
}
