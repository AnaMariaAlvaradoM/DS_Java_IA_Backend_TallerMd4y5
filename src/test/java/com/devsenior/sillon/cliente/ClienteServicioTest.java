package com.devsenior.sillon.cliente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.AdditionalAnswers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devsenior.sillon.salon.Salon;

@ExtendWith(MockitoExtension.class)
class ClienteServicioTest {

    @Mock
    private ClienteRepository clienteRepository;

    @InjectMocks
    private ClienteServicio clienteServicio;

    private final Salon salon = mock(Salon.class);

    @BeforeEach
    void preparar() {
        when(salon.getId()).thenReturn(1L);
    }

    @ParameterizedTest(name = "{0} se guarda como {1}")
    @CsvSource({"300 111 2233, 3001112233", "+57 (300) 111-2233, +573001112233"})
    void creaAlClienteSoloConDigitosYMas(String telefono, String esperado) {
        when(clienteRepository.findBySalonIdAndTelefono(1L, esperado)).thenReturn(Optional.empty());
        when(clienteRepository.save(any())).then(AdditionalAnswers.returnsFirstArg());

        Cliente cliente = clienteServicio.buscarOCrear(salon, " Valentina Ruiz ", telefono);

        assertThat(cliente.getTelefono()).isEqualTo(esperado);
        assertThat(cliente.getNombre()).isEqualTo("Valentina Ruiz");
    }

    @ParameterizedTest(name = "{0} encuentra a la misma persona")
    @ValueSource(strings = {"300 111 2233", "300-111-2233", "3001112233"})
    void unClienteExistenteNoSeDuplicaYConservaSuNombre(String telefono) {
        Cliente valentina = new Cliente("Valentina Ruiz", "3001112233", salon);
        when(clienteRepository.findBySalonIdAndTelefono(1L, "3001112233")).thenReturn(Optional.of(valentina));

        Cliente cliente = clienteServicio.buscarOCrear(salon, "Otro nombre", telefono);

        assertThat(cliente).isSameAs(valentina);
        assertThat(cliente.getNombre()).isEqualTo("Valentina Ruiz");
        verify(clienteRepository, never()).save(any());
    }
}
