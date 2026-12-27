package com.devsenior.sillon.salon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GeneradorSlugTest {

    @Mock
    private SalonRepository salonRepository;

    @InjectMocks
    private GeneradorSlug generadorSlug;

    @ParameterizedTest(name = "{0} queda {1}")
    @CsvSource({
            "Barbería La Navaja, barberia-la-navaja",
            "Peluquería Ñandú, peluqueria-nandu",
            "¡Salón & Spa 24/7!, salon-spa-24-7",
            "!!!, salon"
    })
    void convierteElNombreEnSlug(String nombre, String esperado) {
        assertThat(generadorSlug.generar(nombre)).isEqualTo(esperado);
    }

    @Test
    void siElSlugExisteAgregaElNumeroDos() {
        when(salonRepository.existsBySlug("barberia-la-navaja")).thenReturn(true);
        when(salonRepository.existsBySlug("barberia-la-navaja-2")).thenReturn(false);

        assertThat(generadorSlug.generar("Barbería La Navaja")).isEqualTo("barberia-la-navaja-2");
    }

    @Test
    void siTambienExisteElDosAgregaElTres() {
        when(salonRepository.existsBySlug("barberia-la-navaja")).thenReturn(true);
        when(salonRepository.existsBySlug("barberia-la-navaja-2")).thenReturn(true);
        when(salonRepository.existsBySlug("barberia-la-navaja-3")).thenReturn(false);

        assertThat(generadorSlug.generar("Barbería La Navaja")).isEqualTo("barberia-la-navaja-3");
    }
}
