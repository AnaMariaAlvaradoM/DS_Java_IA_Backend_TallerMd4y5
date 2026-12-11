package com.devsenior.sillon.ia;

import com.devsenior.sillon.compartido.excepciones.PagoRequeridoException;
import com.devsenior.sillon.compartido.excepciones.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.SalonRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CreditoServiceTest {

    private SalonRepository salonRepository;
    private CreditoService creditoService;

    private static final Long SALON_ID = 1L;

    @BeforeEach
    void setUp() {

        salonRepository = mock(SalonRepository.class);
        creditoService = new CreditoService(salonRepository);
    }

    @Test
    void debePermitirOperacionCuandoHayCreditos() {

        when(salonRepository.consultarCreditos(SALON_ID))
                .thenReturn(Optional.of(10));

        assertDoesNotThrow(() ->
                creditoService.verificar(SALON_ID));

        verify(salonRepository, never())
                .consumirCredito(SALON_ID);
    }

    @Test
    void debeRechazarOperacionSinCreditos() {

        when(salonRepository.consultarCreditos(SALON_ID))
                .thenReturn(Optional.of(0));

        assertThrows(
                PagoRequeridoException.class,
                () -> creditoService.verificar(SALON_ID)
        );

        verify(salonRepository, never())
                .consumirCredito(SALON_ID);
    }

    @Test
    void debeRechazarSalonInexistente() {

        when(salonRepository.consultarCreditos(SALON_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                () -> creditoService.verificar(SALON_ID)
        );
    }

    @Test
    void debeConsumirCreditoYRetornarSaldo() {

        when(salonRepository.consumirCredito(SALON_ID))
                .thenReturn(1);

        when(salonRepository.consultarCreditos(SALON_ID))
                .thenReturn(Optional.of(9));

        int restantes = creditoService.consumir(SALON_ID);

        assertEquals(9, restantes);

        verify(salonRepository, times(1))
                .consumirCredito(SALON_ID);
    }

    @Test
    void debePermitirConsumirUltimoCredito() {

        when(salonRepository.consumirCredito(SALON_ID))
                .thenReturn(1);

        when(salonRepository.consultarCreditos(SALON_ID))
                .thenReturn(Optional.of(0));

        assertEquals(
                0,
                creditoService.consumir(SALON_ID)
        );
    }

    @Test
    void debeRechazarConsumoCuandoSeAgotaElSaldo() {

        when(salonRepository.consumirCredito(SALON_ID))
                .thenReturn(0);

        when(salonRepository.consultarCreditos(SALON_ID))
                .thenReturn(Optional.of(0));

        assertThrows(
                PagoRequeridoException.class,
                () -> creditoService.consumir(SALON_ID)
        );
    }

    @Test
    void debeRechazarConsumoDeSalonInexistente() {

        when(salonRepository.consumirCredito(SALON_ID))
                .thenReturn(0);

        when(salonRepository.consultarCreditos(SALON_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                () -> creditoService.consumir(SALON_ID)
        );
    }
}