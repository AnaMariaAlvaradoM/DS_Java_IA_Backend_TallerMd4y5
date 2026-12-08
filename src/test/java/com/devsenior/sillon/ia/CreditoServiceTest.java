package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

@ExtendWith(MockitoExtension.class)
class CreditoServiceTest {

    @Mock
    private SalonRepository salonRepository;

    private CreditoService creditoService;

    @BeforeEach
    void setUp() {
        creditoService = new CreditoService(salonRepository);
    }

    @Test
    void rechazaLaVerificacionSiElSalonNoTieneCreditos() {
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon(0)));

        PagoRequeridoException ex = assertThrows(PagoRequeridoException.class,
                () -> creditoService.verificar(1L));

        assertEquals(402, ex.getCodigo());
        verify(salonRepository, never()).consumirCredito(anyLong());
    }

    @Test
    void rechazaElConsumoSiLaActualizacionNoRestaFilas() {
        when(salonRepository.consumirCredito(1L)).thenReturn(0);

        PagoRequeridoException ex = assertThrows(PagoRequeridoException.class,
                () -> creditoService.consumir(1L));

        assertEquals(402, ex.getCodigo());
        verify(salonRepository, never()).obtenerCreditosIa(anyLong());
    }

    @Test
    void consumeUnCreditoYDevuelveLosRestantes() {
        when(salonRepository.consumirCredito(1L)).thenReturn(1);
        when(salonRepository.obtenerCreditosIa(1L)).thenReturn(Optional.of(9));

        assertEquals(9, creditoService.consumir(1L));
        verify(salonRepository).consumirCredito(1L);
        verify(salonRepository).obtenerCreditosIa(1L);
    }

    @Test
    void responde404SiElSalonNoExisteAlVerificar() {
        when(salonRepository.findById(7L)).thenReturn(Optional.empty());

        NoEncontradoException ex = assertThrows(NoEncontradoException.class,
                () -> creditoService.verificar(7L));

        assertEquals(404, ex.getCodigo());
    }

    private Salon salon(int creditos) {
        return new Salon("Barbería", "barberia", "Bogotá", "Calle 1", "3001234567",
                Plan.GRATIS, creditos, ConfiguracionSalon.porDefecto(), LocalDateTime.of(2026, 10, 20, 9, 0));
    }
}
