package com.devsenior.sillon.cita.dto;

/**
 * Datos verificados de una cita listos para redactar un recordatorio.
 */
public record DatosRecordatorioCita(
        String nombreSalon,
        String nombreCliente,
        String telefonoCliente,
        String datos
) {
}
