package com.devsenior.sillon.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.time.Clock;

import org.hibernate.exception.DataException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import com.devsenior.sillon.compartido.ManejadorErrores;
import com.devsenior.sillon.usuario.Rol;

@ExtendWith(MockitoExtension.class)
class RegistroServicioTest {

    private static final RegistroPeticion PETICION = new RegistroPeticion("Barbería La Navaja", "Medellín",
            "Calle 10 # 43-20", "6045551234", "Camilo Ríos", "camilo@navaja.co", "secreta123");

    @Mock
    private AuthServicio authServicio;

    @InjectMocks
    private RegistroServicio registroServicio;

    @Test
    void siOtroSalonOcupoElSlugLoIntentaDeNuevo() {
        AuthRespuesta sesion = new AuthRespuesta("t", "Bearer", 120, 1L, "Camilo", Rol.DUENO, 1L, "navaja-2");
        when(authServicio.registrar(PETICION)).thenThrow(new DataIntegrityViolationException("slug repetido"))
                .thenReturn(sesion);

        assertThat(registroServicio.registrar(PETICION)).isEqualTo(sesion);
    }

    @Test
    void siLaBaseNoAdmiteElValorNoInsisteYEsUn400() {
        DataIntegrityViolationException error = new DataIntegrityViolationException("carácter nulo",
                new DataException("carácter nulo", new SQLException()));
        when(authServicio.registrar(PETICION)).thenThrow(error);

        assertThatThrownBy(() -> registroServicio.registrar(PETICION)).isSameAs(error);
        verify(authServicio, times(1)).registrar(PETICION);
        assertThat(new ManejadorErrores(Clock.systemUTC()).datoRepetido(error).getStatusCode().value())
                .isEqualTo(400);
    }
}
