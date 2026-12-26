package com.devsenior.sillon.cita;

import com.devsenior.sillon.ia.Factura;

/** Borrador para que una persona lo revise: Sillón no lo envía. */
public record RecordatorioRespuesta(Long citaId, String telefonoCliente, String mensaje, int creditosRestantes,
        Factura factura) {
}
