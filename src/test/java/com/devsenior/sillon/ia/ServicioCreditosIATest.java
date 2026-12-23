package com.devsenior.sillon.ia;

import com.devsenior.sillon.compartido.excepcion.PagoRequeridoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.repository.SalonRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicioCreditosIATest {

    @Mock
    private SalonRepository salonRepository;

    @InjectMocks
    private ServicioCreditosIA servicioCreditosIA;

    @Test
    @DisplayName("verificar_salonConCreditos_noLanzaExcepcion")
    void verificar_salonConCreditos_noLanzaExcepcion() {
        when(salonRepository.obtenerCreditosIaPorId(1L)).thenReturn(Optional.of(5));

        assertDoesNotThrow(() -> servicioCreditosIA.verificar(1L));
    }

    @Test
    @DisplayName("verificar_salonSinCreditos_lanzaPagoRequeridoException")
    void verificar_salonSinCreditos_lanzaPagoRequeridoException() {
        when(salonRepository.obtenerCreditosIaPorId(1L)).thenReturn(Optional.of(0));

        assertThrows(PagoRequeridoException.class, () -> servicioCreditosIA.verificar(1L));
    }

    @Test
    @DisplayName("verificar_salonInexistente_lanzaRecursoNoEncontradoException")
    void verificar_salonInexistente_lanzaRecursoNoEncontradoException() {
        when(salonRepository.obtenerCreditosIaPorId(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> servicioCreditosIA.verificar(99L));
    }

    @Test
    @DisplayName("consumir_salonConCreditos_descuentaYRetornaRestantes")
    void consumir_salonConCreditos_descuentaYRetornaRestantes() {
        when(salonRepository.descontarCreditoSiDisponible(1L)).thenReturn(1);
        when(salonRepository.obtenerCreditosIaPorId(1L)).thenReturn(Optional.of(9));

        int restantes = servicioCreditosIA.consumir(1L);

        assertEquals(9, restantes);
        verify(salonRepository).descontarCreditoSiDisponible(1L);
        verify(salonRepository, never()).existsById(1L);
    }

    @Test
    @DisplayName("consumir_salonSinCreditos_lanzaPagoRequeridoException")
    void consumir_salonSinCreditos_lanzaPagoRequeridoException() {
        when(salonRepository.descontarCreditoSiDisponible(1L)).thenReturn(0);
        when(salonRepository.existsById(1L)).thenReturn(true);

        assertThrows(PagoRequeridoException.class, () -> servicioCreditosIA.consumir(1L));
        verify(salonRepository, never()).obtenerCreditosIaPorId(1L);
    }

    @Test
    @DisplayName("consumir_salonInexistente_lanzaRecursoNoEncontradoException")
    void consumir_salonInexistente_lanzaRecursoNoEncontradoException() {
        when(salonRepository.descontarCreditoSiDisponible(99L)).thenReturn(0);
        when(salonRepository.existsById(99L)).thenReturn(false);

        assertThrows(RecursoNoEncontradoException.class, () -> servicioCreditosIA.consumir(99L));
        verify(salonRepository, never()).obtenerCreditosIaPorId(99L);
    }
}
