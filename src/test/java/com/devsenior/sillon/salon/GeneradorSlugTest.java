package com.devsenior.sillon.salon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GeneradorSlugTest {

    @Mock
    private SalonRepository salonRepository;

    @Test
    void quitaTildesYEspacios() {
        assertEquals("barberia-la-navaja", GeneradorSlug.normalizar("Barbería La Navaja"));
    }

    @Test
    void reemplazaSimbolosYRecortaGuiones() {
        assertEquals("cafe-bar", GeneradorSlug.normalizar("  Café & Bar  "));
    }

    @Test
    void usaSalonCuandoElNombreNoAportaLetras() {
        assertEquals("salon", GeneradorSlug.normalizar("!!!"));
    }

    @Test
    void agregaSufijoCuandoElSlugYaExiste() {
        GeneradorSlug generador = new GeneradorSlug(salonRepository);
        when(salonRepository.existsBySlug("barberia-la-navaja")).thenReturn(true);
        when(salonRepository.existsBySlug("barberia-la-navaja-2")).thenReturn(false);

        assertEquals("barberia-la-navaja-2", generador.generar("Barbería La Navaja"));
    }
}