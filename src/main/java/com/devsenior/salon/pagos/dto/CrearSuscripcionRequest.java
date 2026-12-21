package com.devsenior.salon.pagos.dto;

import com.devsenior.salon.pagos.model.TipoCompra;
import jakarta.validation.constraints.NotNull;

public class CrearSuscripcionRequest {

    @NotNull
    private TipoCompra plan;
    public TipoCompra getPlan() {
        return plan;
    }

    public void setPlan(TipoCompra plan) {
        this.plan = plan;
    }
}