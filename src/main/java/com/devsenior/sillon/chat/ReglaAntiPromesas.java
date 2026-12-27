package com.devsenior.sillon.chat;

import java.text.Normalizer;
import java.util.Locale;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

/**
 * Detecta si la IA menciona algo que el salón no ha ofrecido. Se revisa en Java porque un cliente puede engañar al
 * prompt. Bloquear una respuesta inocente se acepta: es mejor que prometer algo indebido.
 */
@Component
public class ReglaAntiPromesas {

    static final String MENSAJE_SEGURO =
            "Esa solicitud la revisa directamente una persona del salón, que lo contactará pronto.";

    /** Raíces sin tildes: "promocion" cubre "Promoción" y "promociones". */
    private static final String[] PROHIBIDAS = {"descuento", "cupon", "gratis", "promocion", "reembols"};

    public boolean incumple(String respuesta) {
        String texto = normalizar(respuesta);
        return Stream.of(PROHIBIDAS).anyMatch(texto::contains);
    }

    /** Quita tildes, mayúsculas y caracteres invisibles que podrían partir una palabra. */
    private static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFKD)
                .replaceAll("[\\p{M}\\p{Cf}]+", "")
                .toLowerCase(Locale.ROOT);
    }
}
