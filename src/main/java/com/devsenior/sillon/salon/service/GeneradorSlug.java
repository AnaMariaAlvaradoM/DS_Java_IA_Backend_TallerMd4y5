package com.devsenior.sillon.salon.service;

import com.devsenior.sillon.salon.repository.SalonRepository;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Genera slugs únicos y aptos para URL a partir del nombre de un salón.
 */
@Service
public class GeneradorSlug {

    private final SalonRepository salonRepository;

    public GeneradorSlug(SalonRepository salonRepository) {
        this.salonRepository = salonRepository;
    }

    public String generarUnico(String nombre) {
        String base = normalizar(nombre);
        if (!salonRepository.existsBySlug(base)) {
            return base;
        }
        int sufijo = 2;
        while (salonRepository.existsBySlug(base + "-" + sufijo)) {
            sufijo++;
        }
        return base + "-" + sufijo;
    }

    private String normalizar(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return "salon";
        }
        String sinTildes = Normalizer.normalize(nombre, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        String slug = sinTildes.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return slug.isEmpty() ? "salon" : slug;
    }
}
