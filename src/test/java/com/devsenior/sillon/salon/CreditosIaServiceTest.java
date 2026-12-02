package com.devsenior.sillon.salon;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.devsenior.sillon.compartido.excepcion.PagoRequeridoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CreditosIaServiceTest {

    @Mock
    private SalonRepository salonRepository;

    private CreditosIaService creditosIaService;

    @BeforeEach
    void setUp() {
        creditosIaService = new CreditosIaService(salonRepository);
    }

    @Test
    void verificarCreditosPasaCuandoElSalonTieneDisponibles() {
        Salon salon = crearSalonConCreditos(1L, 5);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        assertDoesNotThrow(() -> creditosIaService.verificarCreditos(1L));
    }

    @Test
    void verificarCreditosLanza402CuandoNoHayCreditos() {
        Salon salon = crearSalonConCreditos(1L, 0);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        assertThrows(PagoRequeridoException.class, () -> creditosIaService.verificarCreditos(1L));
    }

    @Test
    void verificarCreditosLanza404CuandoSalonNoExiste() {
        when(salonRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> creditosIaService.verificarCreditos(99L));
    }

    @Test
    void consumirCreditoDescuentaDeFormaAtomicaYRetornaRestantes() {
        Salon salonActualizado = crearSalonConCreditos(1L, 9);
        when(salonRepository.descontarCreditoSiDisponible(1L)).thenReturn(1);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salonActualizado));

        int restantes = creditosIaService.consumirCredito(1L);

        assertEquals(9, restantes);
        verify(salonRepository).descontarCreditoSiDisponible(1L);
    }

    @Test
    void consumirCreditoLanza402SiActualizacionAtomicaDevuelveCeroFilas() {
        when(salonRepository.descontarCreditoSiDisponible(1L)).thenReturn(0);

        assertThrows(PagoRequeridoException.class, () -> creditosIaService.consumirCredito(1L));
    }

    private Salon crearSalonConCreditos(Long id, int creditos) {
        Salon salon = new Salon();
        salon.setId(id);
        salon.setNombre("Barbería La Navaja");
        salon.setCreditosIa(creditos);
        return salon;
    }
}
