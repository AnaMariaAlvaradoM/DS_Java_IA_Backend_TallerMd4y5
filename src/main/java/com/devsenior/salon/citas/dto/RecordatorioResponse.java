package com.devsenior.salon.citas.dto;

import com.devsenior.salon.ia.model.FacturaIa;

public record RecordatorioResponse(
        Long citaId,
        String telefonoCliente,
        String mensaje,
        Integer creditosRestantes,
        FacturaIa factura
) {
}