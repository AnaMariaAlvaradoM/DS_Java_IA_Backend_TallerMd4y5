package com.devsenior.sillon.cita;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** El JSON que debe responder la IA, según prompts/recordatorio.txt. */
record MensajeRecordatorio(@NotBlank @Size(max = 700) String mensaje) {
}
