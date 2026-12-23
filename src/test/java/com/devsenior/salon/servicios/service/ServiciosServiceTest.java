package com.devsenior.salon.servicios.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.devsenior.salon.salon.model.Salon;
import com.devsenior.salon.salon.repository.SalonRepository;
import com.devsenior.salon.security.UsuarioAutenticado;
import com.devsenior.salon.servicios.dto.CrearServicioRequest;
import com.devsenior.salon.servicios.model.Servicio;
import com.devsenior.salon.servicios.repository.ServicioRepository;
import com.devsenior.salon.usuarios.model.RolUsuario;
import com.devsenior.salon.usuarios.repository.UsuarioRepository;

class ServiciosServiceTest {

    private ServicioRepository servicioRepository;
    private SalonRepository salonRepository;
    private UsuarioRepository usuarioRepository;
    private ServiciosService serviciosService;
    private Salon salon;

    @BeforeEach
    void setUp() {

        servicioRepository =
                mock(ServicioRepository.class);

        salonRepository =
                mock(SalonRepository.class);

        usuarioRepository =
                mock(UsuarioRepository.class);

        serviciosService =
                new ServiciosService(
                        servicioRepository,
                        salonRepository,
                        usuarioRepository);

        salon = new Salon();
        salon.setId(1L);

        when(salonRepository.findById(1L))
                .thenReturn(Optional.of(salon));

        when(servicioRepository.save(any(Servicio.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));
    }

    @Test
    void duenoCreaServicioEnSuSalon() {

        UsuarioAutenticado actor =
                new UsuarioAutenticado(
                        3L,
                        "owner@example.com",
                        RolUsuario.DUENO,
                        1L);

        var response =
                serviciosService.crearServicio(
                        request(30),
                        actor);

        var captor =
                forClass(Servicio.class);

        verify(servicioRepository)
                .save(captor.capture());

        Servicio servicioGuardado =
                captor.getValue();

        assertEquals(
                "Corte de cabello",
                response.getNombre());

        assertEquals(
                "Corte personalizado",
                servicioGuardado.getDescripcion());

        assertEquals(
                30,
                servicioGuardado.getDuracionMinutos());

        assertEquals(
                25000,
                servicioGuardado.getPrecio());

        assertEquals(
                salon,
                servicioGuardado.getSalon());
    }

    @Test
    void estilistaNoPuedeCrearServicios() {

        UsuarioAutenticado actor =
                new UsuarioAutenticado(
                        2L,
                        "stylist@example.com",
                        RolUsuario.ESTILISTA,
                        1L);

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> serviciosService.crearServicio(
                                request(30),
                                actor));

        assertEquals(
                HttpStatus.FORBIDDEN,
                exception.getStatusCode());

        assertEquals(
                "No puedes crear servicios",
                exception.getReason());

        verify(salonRepository, never())
                .findById(any());

        verify(servicioRepository, never())
                .save(any(Servicio.class));
    }

    @Test
    void rechazaDuracionesFueraDelRango() {

        UsuarioAutenticado actor =
                new UsuarioAutenticado(
                        3L,
                        "owner@example.com",
                        RolUsuario.DUENO,
                        1L);

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> serviciosService.crearServicio(
                                request(481),
                                actor));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode());

        assertEquals(
                "La duración del servicio debe estar entre 15 y 480 minutos",
                exception.getReason());

        verify(salonRepository, never())
                .findById(1L);

        verify(servicioRepository, never())
                .save(any(Servicio.class));
    }

    private CrearServicioRequest request(
            int duracionMinutos) {

        CrearServicioRequest request =
                new CrearServicioRequest();

        request.setNombre(
                "Corte de cabello");

        request.setDescripcion(
                "Corte personalizado");

        request.setPrecio(
                25000);

        request.setDuracionMinutos(
                duracionMinutos);

        return request;
    }
}