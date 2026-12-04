package com.devsenior.sillon.salon;

import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.Locale;

@Component
public class GeneradorSlug {

    // Inyeccion de dependencias
    private final SalonRepository salonRepository;
    public GeneradorSlug(SalonRepository salonRepository) {
        this.salonRepository = salonRepository;
    }

    public String generar (String nombre) {

        // Primer se quitan los acentos y se normaliza el texto
        String base = Normalizer.normalize(
                nombre, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");

        String slug = base;
        int contador = 2;

        while (salonRepository.existsBySlug(slug)) {
            slug = base + "-" + contador;
            contador++;
        }
        return slug;
    }

}
