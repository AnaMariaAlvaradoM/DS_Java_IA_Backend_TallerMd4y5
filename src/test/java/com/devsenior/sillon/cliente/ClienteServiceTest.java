package com.devsenior.sillon.cliente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.devsenior.sillon.cliente.dto.ClienteResponse;
import com.devsenior.sillon.compartido.excepcion.SolicitudInvalidaException;
import com.devsenior.sillon.salon.Salon;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {

    @Mock
    private ClienteRepository clienteRepository;

    private ClienteService clienteService;

    @BeforeEach
    void setUp() {
        clienteService = new ClienteService(clienteRepository, new ClienteMapper());
    }

    @Test
    void normalizaTelefonoConservandoDigitosYSignoMas() {
        assertEquals("+573001234567", ClienteService.normalizarTelefono("+57 (300) 123-4567"));
        assertEquals("3105558899", ClienteService.normalizarTelefono("310 555-8899"));
    }

    @Test
    void lanza400AlNormalizarTelefonoNuloOVacio() {
        assertThrows(SolicitudInvalidaException.class, () -> ClienteService.normalizarTelefono(null));
        assertThrows(SolicitudInvalidaException.class, () -> ClienteService.normalizarTelefono("   "));
        assertThrows(SolicitudInvalidaException.class, () -> ClienteService.normalizarTelefono("--- () abc"));
    }

    @Test
    void reutilizaClienteExistenteEnElSalonPorTelefonoNormalizado() {
        Salon salon = crearSalon(1L);
        Cliente existente = new Cliente();
        existente.setId(20L);
        existente.setNombre("Carlos Ruiz");
        existente.setTelefono("+573001112233");
        existente.setSalon(salon);

        when(clienteRepository.findBySalonIdAndTelefono(1L, "+573001112233"))
                .thenReturn(Optional.of(existente));

        Cliente resultado = clienteService.buscarOCrear(salon, "Carlos", "+57 300 111 2233");

        assertSame(existente, resultado);
        verify(clienteRepository, never()).save(any());
    }

    @Test
    void creaNuevoClienteSiNoExisteEnElSalon() {
        Salon salon = crearSalon(1L);
        when(clienteRepository.findBySalonIdAndTelefono(1L, "3009998877")).thenReturn(Optional.empty());
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(inv -> {
            Cliente c = inv.getArgument(0);
            c.setId(25L);
            return c;
        });

        Cliente resultado = clienteService.buscarOCrear(salon, "  Laura Gómez  ", "300-999-8877");

        ArgumentCaptor<Cliente> captor = ArgumentCaptor.forClass(Cliente.class);
        verify(clienteRepository).save(captor.capture());
        Cliente guardado = captor.getValue();

        assertEquals("Laura Gómez", guardado.getNombre());
        assertEquals("3009998877", guardado.getTelefono());
        assertSame(salon, guardado.getSalon());
        assertEquals(25L, resultado.getId());
    }

    @Test
    void listaClientesPorSalon() {
        Salon salon = crearSalon(1L);
        Cliente cliente = new Cliente();
        cliente.setId(30L);
        cliente.setNombre("Mateo");
        cliente.setTelefono("3112223344");
        cliente.setSalon(salon);

        when(clienteRepository.findBySalonId(1L)).thenReturn(List.of(cliente));

        List<ClienteResponse> lista = clienteService.listarPorSalon(1L);

        assertEquals(1, lista.size());
        assertEquals(30L, lista.get(0).id());
        assertEquals("Mateo", lista.get(0).nombre());
        assertEquals("3112223344", lista.get(0).telefono());
    }

    private Salon crearSalon(Long id) {
        Salon salon = new Salon();
        salon.setId(id);
        return salon;
    }
}
