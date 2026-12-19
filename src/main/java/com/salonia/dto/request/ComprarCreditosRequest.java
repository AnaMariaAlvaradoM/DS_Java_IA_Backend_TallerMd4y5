package com.salonia.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ComprarCreditosRequest(
        @NotNull Long salonId,
        @NotNull @Positive Integer cantidad
) {
}
