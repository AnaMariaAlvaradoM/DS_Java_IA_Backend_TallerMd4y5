package com.devsenior.sillon.cita.dto;

import com.devsenior.sillon.ia.dto.FacturaIa;

/**
 * Respuesta al generar un borrador de recordatorio de cita con IA.
 */
public record RecordatorioResponse(
        Long citaId,
        String telefonoCliente,
        String mensaje,
        int creditosRestantes,
        FacturaIa factura
) {
}
