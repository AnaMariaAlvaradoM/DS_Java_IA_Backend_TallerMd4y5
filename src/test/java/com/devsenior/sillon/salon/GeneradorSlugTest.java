package com.devsenior.sillon.salon;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    @ParameterizedTest(name = "\"{0}\" → {1}")
    @CsvSource({
            "Barbería La Navaja, barberia-la-navaja",
            "Salón Aurora, salon-aurora",
            "'  ¡Peluquería  Ñandú & Co.!  ', peluqueria-nandu-co"
    })
    void normalizar_quitaTildesEspaciosYSimbolos(String nombre, String esperado) {
        assertEquals(esperado, GeneradorSlug.normalizar(nombre));
    }

    @Test
    void generarUnico_siYaExisteAgregaUnNumero() {
        when(salonRepository.existsBySlug("barberia-la-navaja")).thenReturn(true);
        when(salonRepository.existsBySlug("barberia-la-navaja-2")).thenReturn(true);
        when(salonRepository.existsBySlug("barberia-la-navaja-3")).thenReturn(false);

        assertEquals("barberia-la-navaja-3", generadorSlug.generarUnico("Barbería La Navaja"));
    }
}
