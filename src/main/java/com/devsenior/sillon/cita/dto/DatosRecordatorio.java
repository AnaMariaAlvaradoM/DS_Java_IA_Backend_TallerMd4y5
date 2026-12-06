package com.devsenior.sillon.cita.dto;

/**
 * Datos verificados que arma Java para el recordatorio. La IA solo redacta el mensaje con ellos.
 */
public record DatosRecordatorio(
        Long citaId,
        Long salonId,
        String salonNombre,
        String clienteNombre,
        String clienteTelefono,
        String datos
) {
}
