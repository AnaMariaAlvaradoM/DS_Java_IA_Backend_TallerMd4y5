package com.devsenior.sillon.usuario;

import com.devsenior.sillon.compartido.excepciones.PagoRequeridoException;

import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;

import com.devsenior.sillon.usuario.dto.EstilistaRequest;
import com.devsenior.sillon.usuario.dto.EstilistaResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.springframework.test.util.ReflectionTestUtils;

class EstilistaServiceTest {

    private UsuarioRepository usuarioRepository;
    private SalonRepository salonRepository;
    private ServicioRepository servicioRepository;
    private PasswordEncoder passwordEncoder;

    private EstilistaService estilistaService;

    private Salon salon;
    private Servicio servicio;
    private EstilistaRequest request;

    private static final Long SALON_ID = 1L;
    private static final Long SERVICIO_ID = 2L;
    private static final Long ESTILISTA_ID = 10L;

    private static final int LIMITE_GRATIS = 2;

    private static final String EMAIL =
            "mateo@ejemplo.com";

    private static final String PASSWORD =
            "Prueba123";

    private static final String PASSWORD_CODIFICADA =
            "password-codificada-de-prueba";

    @BeforeEach
    void configurar() {

        usuarioRepository = mock(UsuarioRepository.class);
        salonRepository = mock(SalonRepository.class);
        servicioRepository = mock(ServicioRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);

        estilistaService = new EstilistaService(
                usuarioRepository,
                salonRepository,
                servicioRepository,
                new EstilistaMapper(),
                passwordEncoder,
                LIMITE_GRATIS
        );

        salon = mock(Salon.class);
        servicio = mock(Servicio.class);

        when(salon.getId()).thenReturn(SALON_ID);

        when(salonRepository.findById(SALON_ID))
                .thenReturn(Optional.of(salon));

        request = new EstilistaRequest(
                "Mateo Gil",
                EMAIL,
                PASSWORD,
                List.of(SERVICIO_ID)
        );
    }

    // PL01 y PL02

    @ParameterizedTest
    @ValueSource(longs = {0L, 1L})
    void debePermitirCrearEstilistaGratisDentroDelLimite(
            long cantidadExistente) {

        prepararPlanGratis(cantidadExistente);
        prepararRegistroValido();

        EstilistaResponse resultado =
                estilistaService.crearEstilista(
                        SALON_ID,
                        request
                );

        verificarEstilistaCreado(resultado);

        InOrder orden = inOrder(
                usuarioRepository,
                servicioRepository,
                passwordEncoder
        );

        orden.verify(usuarioRepository)
                .countBySalonIdAndRol(
                        SALON_ID,
                        Rol.ESTILISTA
                );

        orden.verify(usuarioRepository)
                .existsByEmail(EMAIL);

        orden.verify(servicioRepository)
                .findByIdAndSalonId(
                        SERVICIO_ID,
                        SALON_ID
                );

        orden.verify(passwordEncoder)
                .encode(PASSWORD);

        orden.verify(usuarioRepository)
                .saveAndFlush(any(Usuario.class));
    }

    // PL03 y PL04

    @ParameterizedTest
    @ValueSource(longs = {2L, 3L})
    void debeRechazarEstilistaGratisAlAlcanzarElLimite(
            long cantidadExistente) {

        prepararPlanGratis(cantidadExistente);

        assertThrows(
                PagoRequeridoException.class,
                () -> estilistaService.crearEstilista(
                        SALON_ID,
                        request
                )
        );

        verify(usuarioRepository)
                .countBySalonIdAndRol(
                        SALON_ID,
                        Rol.ESTILISTA
                );

        verify(usuarioRepository, never())
                .existsByEmail(anyString());

        verify(usuarioRepository, never())
                .save(any(Usuario.class));

        verify(usuarioRepository, never())
                .saveAndFlush(any(Usuario.class));

        verifyNoInteractions(
                servicioRepository,
                passwordEncoder
        );
    }

    // PL05 y PL06

    @ParameterizedTest
    @ValueSource(longs = {2L, 10L})
    void debePermitirCrearEstilistasSinLimiteEnPro(
            long cantidadExistente) {

        when(salon.getPlan()).thenReturn(Plan.PRO);

        when(usuarioRepository.countBySalonIdAndRol(
                SALON_ID,
                Rol.ESTILISTA
        )).thenReturn(cantidadExistente);

        prepararRegistroValido();

        EstilistaResponse resultado =
                estilistaService.crearEstilista(
                        SALON_ID,
                        request
                );

        verificarEstilistaCreado(resultado);

        verify(usuarioRepository, never())
                .countBySalonIdAndRol(
                        SALON_ID,
                        Rol.ESTILISTA
                );
    }

    // Metodos auxiliares

    private void prepararPlanGratis(
            long cantidadExistente) {

        when(salon.getPlan()).thenReturn(Plan.GRATIS);

        when(usuarioRepository.countBySalonIdAndRol(
                SALON_ID,
                Rol.ESTILISTA
        )).thenReturn(cantidadExistente);
    }

    private void prepararRegistroValido() {

        when(usuarioRepository.existsByEmail(EMAIL))
                .thenReturn(false);

        when(servicio.getNombre())
                .thenReturn("Corte clásico");

        when(servicioRepository.findByIdAndSalonId(
                SERVICIO_ID,
                SALON_ID
        )).thenReturn(Optional.of(servicio));

        when(passwordEncoder.encode(PASSWORD))
                .thenReturn(PASSWORD_CODIFICADA);

        when(usuarioRepository.saveAndFlush(
                any(Usuario.class)
        )).thenAnswer(invocacion -> {

            Usuario usuario = invocacion.getArgument(0);

            ReflectionTestUtils.setField(usuario, "id", ESTILISTA_ID);

            return usuario;
        });
    }

    private void verificarEstilistaCreado(
            EstilistaResponse resultado) {

        ArgumentCaptor<Usuario> captor =
                ArgumentCaptor.forClass(Usuario.class);

        verify(usuarioRepository, times(1))
                .saveAndFlush(captor.capture());

        Usuario usuario = captor.getValue();

        assertEquals(ESTILISTA_ID, usuario.getId());
        assertEquals("Mateo Gil", usuario.getNombre());
        assertEquals(EMAIL, usuario.getEmail());

        assertEquals(
                PASSWORD_CODIFICADA,
                usuario.getPassword()
        );

        assertEquals(Rol.ESTILISTA, usuario.getRol());
        assertTrue(usuario.isActivo());
        assertEquals(salon, usuario.getSalon());

        assertEquals(1, usuario.getServicios().size());

        assertTrue(
                usuario.getServicios().contains(servicio)
        );

        assertEquals(ESTILISTA_ID, resultado.id());
        assertEquals("Mateo Gil", resultado.nombre());
        assertEquals(EMAIL, resultado.email());
        assertTrue(resultado.activo());

        assertEquals(
                List.of("Corte clásico"),
                resultado.servicios()
        );
    }
}