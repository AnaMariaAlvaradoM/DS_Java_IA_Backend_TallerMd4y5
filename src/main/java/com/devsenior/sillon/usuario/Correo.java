package com.devsenior.sillon.usuario;

import java.util.Locale;

/** Deja los correos siempre igual, para que "Camilo@Navaja.co" y "camilo@navaja.co" sean la misma cuenta. */
public final class Correo {

    private Correo() {
    }

    public static String normalizar(String correo) {
        return correo == null ? null : correo.strip().toLowerCase(Locale.ROOT);
    }
}
