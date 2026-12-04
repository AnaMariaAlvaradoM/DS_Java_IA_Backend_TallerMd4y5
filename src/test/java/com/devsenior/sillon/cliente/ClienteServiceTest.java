package com.devsenior.sillon.cliente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private SalonRepository salonRepository;

    private ClienteService clienteService;

    @BeforeEach
    void setUp() {
        clienteService = new ClienteService(clienteRepository, salonRepository, new ClienteMapper());
    }

    @Test
    void buscaOCrearNormalizaYGuardaClienteNuevo() {
        Salon salon = salon();
        when(clienteRepository.findBySalonIdAndTelefono(1L, "3001112233")).thenReturn(Optional.empty());
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        Cliente cliente = clienteService.buscarOCrear(1L, "  Valentina  ", "300 111 2233");

        assertEquals("Valentina", cliente.getNombre());
        assertEquals("3001112233", cliente.getTelefono());
        assertSame(salon, cliente.getSalon());
        verify(clienteRepository).save(cliente);
    }

    @Test
    void devuelveElClienteExistenteSinCrearOtro() {
        Cliente existente = new Cliente(salon(), "Valentina", "3001112233");
        when(clienteRepository.findBySalonIdAndTelefono(1L, "3001112233"))
                .thenReturn(Optional.of(existente));

        Cliente resultado = clienteService.buscarOCrear(1L, "Valentina", "300-111-2233");

        assertSame(existente, resultado);
        verify(clienteRepository, never()).save(any(Cliente.class));
        verify(salonRepository, never()).findById(anyLong());
    }

    @Test
    void normalizaTelefonoSoloConDigitosYMas() {
        assertEquals("+573001112233", clienteService.normalizarTelefono("+57 (300) 111-2233"));
    }

    @Test
    void listaClientesDelSalon() {
        when(clienteRepository.findBySalonIdOrderByNombreAsc(1L)).thenReturn(List.of(
                new Cliente(salon(), "Ana", "3001112233"),
                new Cliente(salon(), "Luis", "3102223344")));

        List<ClienteResponse> respuesta = clienteService.listar(1L);

        assertEquals(2, respuesta.size());
        assertEquals("Ana", respuesta.get(0).nombre());
        assertEquals("3001112233", respuesta.get(0).telefono());
    }

    private Salon salon() {
        return new Salon("Barbería", "barberia", "Bogotá", "Calle 1", "3001234567",
                Plan.GRATIS, 10, ConfiguracionSalon.porDefecto(),
                LocalDateTime.of(2026, 10, 20, 10, 30, 0));
    }
}
