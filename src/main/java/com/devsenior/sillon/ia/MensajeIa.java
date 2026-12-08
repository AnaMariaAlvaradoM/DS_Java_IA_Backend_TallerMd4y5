package com.devsenior.sillon.ia;

import java.util.Objects;

public record MensajeIa(RolMensaje rol, String contenido) {

    public MensajeIa {
        Objects.requireNonNull(rol, "El rol del mensaje es obligatorio");
        if (contenido == null || contenido.isBlank()) {
            throw new IllegalArgumentException("El contenido del mensaje no puede estar vacío");
        }
    }

    public static MensajeIa sistema(String contenido) {
        return new MensajeIa(RolMensaje.SISTEMA, contenido);
    }

    public static MensajeIa usuario(String contenido) {
        return new MensajeIa(RolMensaje.USUARIO, contenido);
    }

    public static MensajeIa asistente(String contenido) {
        return new MensajeIa(RolMensaje.ASISTENTE, contenido);
    }
}
