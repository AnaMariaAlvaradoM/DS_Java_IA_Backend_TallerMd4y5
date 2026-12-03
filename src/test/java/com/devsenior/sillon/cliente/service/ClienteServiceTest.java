package com.devsenior.sillon.cliente.service;

import com.devsenior.sillon.cliente.dto.RespuestaCliente;
import com.devsenior.sillon.cliente.mapper.ClienteMapper;
import com.devsenior.sillon.cliente.model.Cliente;
import com.devsenior.sillon.cliente.repository.ClienteRepository;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.salon.model.Salon;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {

    @Mock
    private ClienteRepository clienteRepository;

    private ClienteService clienteService;

    @BeforeEach
    void configurar() {
        clienteService = new ClienteService(clienteRepository, new ClienteMapper());
    }

    @Test
    void normalizarTelefonoDebeDejarSoloDigitosYSignoMas() {
        assertEquals("+573001234567", ClienteService.normalizarTelefono("+57 (300) 123-4567"));
        assertEquals("3105550199", ClienteService.normalizarTelefono("310 555 0199 ext"));
        assertEquals("", ClienteService.normalizarTelefono(null));
    }

    @Test
    void buscarOCrearDebeRetornarClienteExistenteSinCrearOtro() {
        Salon salon = crearSalon(10L);
        Cliente existente = crearCliente(5L, salon, "Laura", "+573001234567");
        when(clienteRepository.findBySalonIdAndTelefono(10L, "+573001234567"))
                .thenReturn(Optional.of(existente));

        Cliente resultado = clienteService.buscarOCrear(salon, "Laura Nuevo", "+57 300-123-4567");

        assertSame(existente, resultado);
        verify(clienteRepository, never()).save(any());
    }

    @Test
    void buscarOCrearDebeCrearClienteConTelefonoNormalizadoCuandoNoExiste() {
        Salon salon = crearSalon(10L);
        when(clienteRepository.findBySalonIdAndTelefono(10L, "+573109998877"))
                .thenReturn(Optional.empty());
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(inv -> {
            Cliente c = inv.getArgument(0);
            c.setId(8L);
            return c;
        });

        Cliente resultado = clienteService.buscarOCrear(salon, "  Mateo Ríos  ", "+57 (310) 999-8877");

        assertEquals(8L, resultado.getId());
        assertEquals("Mateo Ríos", resultado.getNombre());
        assertEquals("+573109998877", resultado.getTelefono());
        assertSame(salon, resultado.getSalon());
        verify(clienteRepository).save(any(Cliente.class));
    }

    @Test
    void buscarOCrearSinDigitosEnTelefonoDebeLanzar409() {
        Salon salon = crearSalon(10L);

        assertThrows(ReglaDeNegocioException.class, () -> clienteService.buscarOCrear(salon, "Mateo", "---"));
        verify(clienteRepository, never()).save(any());
    }

    @Test
    void listarDebeDevolverClientesDelSalon() {
        Salon salon = crearSalon(10L);
        Cliente c1 = crearCliente(1L, salon, "Carlos", "3001112233");
        Cliente c2 = crearCliente(2L, salon, "Laura", "+573004445566");
        when(clienteRepository.findBySalonIdOrderByNombreAsc(10L)).thenReturn(List.of(c1, c2));

        List<RespuestaCliente> resultado = clienteService.listar(10L);

        assertEquals(2, resultado.size());
        assertEquals("Carlos", resultado.get(0).nombre());
        assertEquals("3001112233", resultado.get(0).telefono());
        assertEquals("Laura", resultado.get(1).nombre());
        assertEquals("+573004445566", resultado.get(1).telefono());
    }

    private Salon crearSalon(Long id) {
        Salon salon = new Salon();
        salon.setId(id);
        salon.setNombre("Barbería La Navaja");
        return salon;
    }

    private Cliente crearCliente(Long id, Salon salon, String nombre, String telefono) {
        Cliente cliente = new Cliente();
        cliente.setId(id);
        cliente.setSalon(salon);
        cliente.setNombre(nombre);
        cliente.setTelefono(telefono);
        return cliente;
    }
}
