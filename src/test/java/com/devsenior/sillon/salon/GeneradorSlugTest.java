package com.devsenior.sillon.salon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GeneradorSlugTest {

    @Mock
    private SalonRepository salonRepository;

    private GeneradorSlug generadorSlug;

    @BeforeEach
    void setUp() {
        generadorSlug = new GeneradorSlug(salonRepository);
    }

    @Test
    void normalizaNombreConTildesYMayusculas() {
        when(salonRepository.existsBySlug("barberia-la-navaja")).thenReturn(false);

        String slug = generadorSlug.generarSlugUnico("Barbería La Navaja");

        assertEquals("barberia-la-navaja", slug);
    }

    @Test
    void limpiaCaracteresEspecialesYGuionesExtremos() {
        when(salonRepository.existsBySlug("salon-el-ella")).thenReturn(false);

        String slug = generadorSlug.generarSlugUnico("  ---Salón Él & Ella!!---  ");

        assertEquals("salon-el-ella", slug);
    }

    @Test
    void agregaSufijoNumericoCuandoYaExisteEnBaseDeDatos() {
        when(salonRepository.existsBySlug("barberia-la-navaja")).thenReturn(true);
        when(salonRepository.existsBySlug("barberia-la-navaja-2")).thenReturn(true);
        when(salonRepository.existsBySlug("barberia-la-navaja-3")).thenReturn(false);

        String slug = generadorSlug.generarSlugUnico("Barbería La Navaja");

        assertEquals("barberia-la-navaja-3", slug);
    }

    @Test
    void usaNombreBasePorDefectoSiSoloTieneSimbolos() {
        when(salonRepository.existsBySlug(anyString())).thenReturn(false);

        String slug = generadorSlug.generarSlugUnico("!!!");

        assertEquals("salon", slug);
    }
}
