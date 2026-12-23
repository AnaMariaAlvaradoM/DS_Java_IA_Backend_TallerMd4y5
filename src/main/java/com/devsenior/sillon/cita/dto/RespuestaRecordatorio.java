package com.devsenior.sillon.cita.dto;

import com.devsenior.sillon.ia.dto.FacturaIA;

/**
 * Respuesta con el borrador de recordatorio generado por IA, los créditos restantes y la factura.
 */
public record RespuestaRecordatorio(
        Long citaId,
        String telefonoCliente,
        String mensaje,
        int creditosRestantes,
        FacturaIA factura
) {
}
