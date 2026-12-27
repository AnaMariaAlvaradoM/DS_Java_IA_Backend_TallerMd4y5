package com.devsenior.sillon.compartido;

import java.util.Locale;

/** Formatos que usan los textos para la IA. */
public final class Textos {

    private Textos() {
    }

    /** Ejemplo: "$35.000". */
    public static String pesos(int valor) {
        return "$" + String.format(Locale.ROOT, "%,d", valor).replace(',', '.');
    }

    /** Un texto escrito por una persona no puede agregar líneas nuevas a lo que recibe la IA. */
    public static String enUnaLinea(String texto) {
        return texto.strip().replaceAll("[\\s\\p{Z}\\p{Cntrl}]+", " ");
    }
}
