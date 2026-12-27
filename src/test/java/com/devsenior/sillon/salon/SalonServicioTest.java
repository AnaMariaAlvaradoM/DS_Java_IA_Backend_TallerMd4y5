package com.devsenior.sillon.salon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;

@ExtendWith(MockitoExtension.class)
class SalonServicioTest {

    @Mock
    private SalonRepository salonRepository;

    @InjectMocks
    private SalonServicio salonServicio;

    @Test
    void guardaElHorarioNuevo() {
        when(salonRepository.findById(1L)).thenReturn(Optional.of(new Salon("Barbería La Navaja",
                "barberia-la-navaja", "Medellín", "Calle 10 # 43-20", "6045551234", 10,
                LocalDateTime.of(2026, 10, 20, 10, 0))));

        SalonRespuesta respuesta = salonServicio.configurar(1L,
                new ConfiguracionPeticion(LocalTime.of(9, 0), LocalTime.of(20, 0), true, 45));

        assertThat(respuesta.configuracion())
                .isEqualTo(new ConfiguracionRespuesta(LocalTime.of(9, 0), LocalTime.of(20, 0), true, 45));
    }

    @ParameterizedTest(name = "de {0} a {1} no se acepta")
    @CsvSource({"19:00, 08:00", "08:00, 08:00"})
    void laAperturaDebeSerAnteriorAlCierre(LocalTime apertura, LocalTime cierre) {
        ConfiguracionPeticion peticion = new ConfiguracionPeticion(apertura, cierre, false, 30);

        assertThatThrownBy(() -> salonServicio.configurar(1L, peticion)).isInstanceOf(ReglaNegocioException.class);
        verifyNoInteractions(salonRepository);
    }

    @Test
    void unSalonInexistenteNoSeEncuentra() {
        when(salonRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> salonServicio.ver(99L)).isInstanceOf(NoEncontradoException.class);
    }
}
