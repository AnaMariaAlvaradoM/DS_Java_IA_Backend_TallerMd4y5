package com.devsenior.sillon.salon;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Genera identificadores URL (slug) normalizados y únicos para cada salón.
 */
@Component
public class GeneradorSlug {

    private static final Pattern PATRON_DIACRITICOS = Pattern.compile("\\p{M}+");

    private final SalonRepository salonRepository;

    public GeneradorSlug(SalonRepository salonRepository) {
        this.salonRepository = salonRepository;
    }

    /**
     * Convierte el nombre en un slug URL seguro y garantiza su unicidad en base de datos.
     */
    public String generarSlugUnico(String nombre) {
        String base = normalizarBase(nombre);
        String candidato = base;
        int sufijo = 2;

        while (salonRepository.existsBySlug(candidato)) {
            candidato = base + "-" + sufijo;
            sufijo++;
        }

        return candidato;
    }

    private String normalizarBase(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return "salon";
        }
        String descompuesto = Normalizer.normalize(nombre, Normalizer.Form.NFD);
        String sinTildes = PATRON_DIACRITICOS.matcher(descompuesto).replaceAll("");
        String limpio = sinTildes.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return limpio.isEmpty() ? "salon" : limpio;
    }
}
