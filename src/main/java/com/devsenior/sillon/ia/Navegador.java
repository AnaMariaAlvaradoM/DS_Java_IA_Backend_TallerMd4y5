package com.devsenior.sillon.ia;

import java.util.List;
import java.util.Map;

/** Lee valores dentro de JSON ya convertido a Map y List sin lanzar excepciones. */
public final class Navegador {

    private Navegador() {
    }

    public static Object en(Object raiz, Object... pasos) {
        Object actual = raiz;
        for (Object paso : pasos) {
            if (actual instanceof Map<?, ?> mapa && paso instanceof String clave) {
                actual = mapa.get(clave);
            } else if (actual instanceof List<?> lista && paso instanceof Integer indice) {
                actual = indice < lista.size() ? lista.get(indice) : null;
            } else {
                return null;
            }
        }
        return actual;
    }

    public static int entero(Object valor) {
        return valor instanceof Number n ? n.intValue() : 0;
    }

    public static double costo(int tokensEntrada, int tokensSalida, double precioEntradaMillon,
                               double precioSalidaMillon) {
        double usd = (tokensEntrada * precioEntradaMillon + tokensSalida * precioSalidaMillon) / 1_000_000.0;
        return Math.round(usd * 1_000_000.0) / 1_000_000.0;
    }
}
