package com.devsenior.sillon.salon;

import java.text.Normalizer;
import java.util.Locale;

import org.springframework.stereotype.Component;

/**
 * Genera el identificador de la URL pública del salón: "Barbería La Navaja" queda barberia-la-navaja.
 * Si ya existe, agrega -2, -3 y así sucesivamente.
 */
@Component
public class GeneradorSlug {

    private static final String SLUG_VACIO = "salon";

    private final SalonRepository salonRepository;

    public GeneradorSlug(SalonRepository salonRepository) {
        this.salonRepository = salonRepository;
    }

    public String generarUnico(String nombre) {
        String base = normalizar(nombre);
        String candidato = base;
        int sufijo = 2;
        while (salonRepository.existsBySlug(candidato)) {
            candidato = base + "-" + sufijo;
            sufijo++;
        }
        return candidato;
    }

    static String normalizar(String nombre) {
        String sinTildes = Normalizer.normalize(nombre == null ? "" : nombre, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        String slug = sinTildes.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return slug.isEmpty() ? SLUG_VACIO : slug;
    }
}
