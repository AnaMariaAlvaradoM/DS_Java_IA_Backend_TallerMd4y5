package com.devsenior.sillon.salon.service;

import com.devsenior.sillon.salon.repository.SalonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GeneradorSlugTest {

    private Set<String> slugsExistentes;
    private GeneradorSlug generadorSlug;

    @BeforeEach
    void setUp() {
        slugsExistentes = new HashSet<>();
        SalonRepository salonRepository = (SalonRepository) Proxy.newProxyInstance(
                SalonRepository.class.getClassLoader(),
                new Class<?>[]{SalonRepository.class},
                (proxy, method, args) -> {
                    if ("existsBySlug".equals(method.getName()) && args != null && args.length == 1) {
                        return slugsExistentes.contains((String) args[0]);
                    }
                    throw new UnsupportedOperationException("Método no soportado en stub: " + method.getName());
                });
        generadorSlug = new GeneradorSlug(salonRepository);
    }

    @Test
    void debeNormalizarNombreConTildesYMayusculas() {
        String slug = generadorSlug.generarUnico("Barbería La Navaja");

        assertEquals("barberia-la-navaja", slug);
    }

    @Test
    void debeReemplazarCaracteresEspecialesYQuitarGuionesEnExtremos() {
        String slug = generadorSlug.generarUnico("  ¡Salón & Spa #1!  ");

        assertEquals("salon-spa-1", slug);
    }

    @Test
    void debeAgregarSufijoDosCuandoSlugBaseYaExiste() {
        slugsExistentes.add("mi-salon");

        String slug = generadorSlug.generarUnico("Mi Salón");

        assertEquals("mi-salon-2", slug);
    }

    @Test
    void debeIncrementarSufijoCuandoHayMultiplesColisiones() {
        slugsExistentes.add("mi-salon");
        slugsExistentes.add("mi-salon-2");

        String slug = generadorSlug.generarUnico("Mi Salón");

        assertEquals("mi-salon-3", slug);
    }

    @Test
    void debeUsarRespaldoSalonSiNombreNoTieneLetrasNiNumeros() {
        assertEquals("salon", generadorSlug.generarUnico("!!!"));
        assertEquals("salon", generadorSlug.generarUnico("   "));
    }
}
