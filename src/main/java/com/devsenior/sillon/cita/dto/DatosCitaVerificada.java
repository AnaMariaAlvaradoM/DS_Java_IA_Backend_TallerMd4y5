package com.devsenior.sillon.cita.dto;

import java.time.LocalDateTime;

/**
 * Datos verificados de una cita extraídos en lectura transaccional para redactar su recordatorio.
 */
public record DatosCitaVerificada(
        Long citaId,
        String salonNombre,
        String salonDireccion,
        String salonCiudad,
        String clienteNombre,
        String clienteTelefono,
        String servicioNombre,
        int duracionMinutos,
        String estilistaNombre,
        LocalDateTime inicio,
        int precio
) {
}
