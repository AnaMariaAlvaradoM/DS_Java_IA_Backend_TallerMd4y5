package com.devsenior.sillon.salon;

import java.text.Normalizer;
import java.util.Locale;

import org.springframework.stereotype.Component;

/** Crea el identificador del salón para su dirección pública: "Barbería La Navaja" queda "barberia-la-navaja". */
@Component
public class GeneradorSlug {

    private static final String SLUG_SIN_NOMBRE = "salon";

    private final SalonRepository salonRepository;

    public GeneradorSlug(SalonRepository salonRepository) {
        this.salonRepository = salonRepository;
    }

    /** Devuelve un slug libre: si ya existe, prueba con "-2", "-3" y así sucesivamente. */
    public String generar(String nombre) {
        String base = normalizar(nombre);
        String slug = base;
        int numero = 2;
        while (salonRepository.existsBySlug(slug)) {
            slug = base + "-" + numero;
            numero++;
        }
        return slug;
    }

    private String normalizar(String nombre) {
        String slug = Normalizer.normalize(nombre, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        return slug.isEmpty() ? SLUG_SIN_NOMBRE : slug;
    }
}
