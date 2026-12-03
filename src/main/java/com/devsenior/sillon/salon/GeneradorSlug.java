package com.devsenior.sillon.salon;

import java.text.Normalizer;

import org.springframework.stereotype.Component;

@Component
public class GeneradorSlug {

    private final SalonRepositorio salonRepositorio;

    public GeneradorSlug(SalonRepositorio salonRepositorio) {
        this.salonRepositorio = salonRepositorio;
    }

    public String generar(String nombre) {
        String base = normalizar(nombre);
        String slug = base;
        int numero = 2;
        while (salonRepositorio.existsBySlug(slug)) {
            slug = base + "-" + numero;
            numero++;
        }
        return slug;
    }

    String normalizar(String nombre) {
        String sinTildes = Normalizer.normalize(nombre, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String slug = sinTildes.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return slug.isEmpty() ? "salon" : slug;
    }
}
