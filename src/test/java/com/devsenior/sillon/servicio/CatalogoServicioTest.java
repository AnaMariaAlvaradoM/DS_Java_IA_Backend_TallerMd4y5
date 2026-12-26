package com.devsenior.sillon.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.salon.SalonRepository;

@ExtendWith(MockitoExtension.class)
class CatalogoServicioTest {

    @Mock
    private ServicioRepository servicioRepository;

    @Mock
    private SalonRepository salonRepository;

    @InjectMocks
    private CatalogoServicio catalogoServicio;

    @Test
    void editarCambiaLosDatosDelServicio() {
        Servicio corte = new Servicio("Corte clásico", null, 45, 35000, true, null);
        when(servicioRepository.findByIdAndSalonId(7L, 1L)).thenReturn(Optional.of(corte));

        ServicioRespuesta respuesta = catalogoServicio.editar(1L, 7L,
                new ServicioPeticion("Corte premium", "Incluye lavado", 60, 40000, false));

        assertThat(respuesta)
                .isEqualTo(new ServicioRespuesta(null, "Corte premium", "Incluye lavado", 60, 40000, false));
    }

    @Test
    void unServicioDeOtroSalonNoSeEncuentra() {
        when(servicioRepository.findByIdAndSalonId(7L, 2L)).thenReturn(Optional.empty());
        ServicioPeticion peticion = new ServicioPeticion("Corte", null, 45, 35000, null);

        assertThatThrownBy(() -> catalogoServicio.editar(2L, 7L, peticion))
                .isInstanceOf(NoEncontradoException.class);
    }

    @Test
    void siNoLlegaActivoQuedaEnTrue() {
        assertThat(new ServicioPeticion("Corte", null, 45, 35000, null).activo()).isTrue();
    }
}
