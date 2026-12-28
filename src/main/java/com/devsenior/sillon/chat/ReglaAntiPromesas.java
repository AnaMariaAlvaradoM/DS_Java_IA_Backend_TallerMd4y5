package com.devsenior.sillon.chat;

import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

@Component
public class ReglaAntiPromesas {

    private static final Pattern PROMESA = Pattern.compile(
            "descuento|cup[oó]n|gratis|promoci[oó]n|reembols",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    public boolean promete(String texto) {
        return texto != null && PROMESA.matcher(texto).find();
    }
}