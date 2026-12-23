package com.devsenior.sillon.auth.service;

import com.devsenior.sillon.auth.dto.RespuestaAuth;
import com.devsenior.sillon.auth.dto.SolicitudLogin;
import com.devsenior.sillon.auth.dto.SolicitudRegistro;
import com.devsenior.sillon.compartido.excepcion.CredencialesInvalidasException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.salon.model.Plan;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import com.devsenior.sillon.salon.service.GeneradorSlug;
import com.devsenior.sillon.seguridad.ServicioJwt;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.usuario.model.Rol;
import com.devsenior.sillon.usuario.model.Usuario;
import com.devsenior.sillon.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServicioAuthTest {

    @Mock
    private SalonRepository salonRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private GeneradorSlug generadorSlug;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ServicioJwt servicioJwt;

    private ServicioAuth servicioAuth;

    @BeforeEach
    void configurar() {
        servicioAuth = new ServicioAuth(
                salonRepository,
                usuarioRepository,
                generadorSlug,
                passwordEncoder,
                servicioJwt,
                10
        );
    }

    @Test
    void registrarDebeCrearSalonYDuenoConCorreoNormalizadoYDevolverToken() {
        SolicitudRegistro solicitud = new SolicitudRegistro(
                "Barbería La Navaja",
                "Bogotá",
                "Calle 100 # 15-20",
                "3001234567",
                "Carlos Pérez",
                "  Carlos@Navaja.CO ",
                "claveSegura123"
        );

        when(usuarioRepository.existsByEmail("carlos@navaja.co")).thenReturn(false);
        when(generadorSlug.generarUnico("Barbería La Navaja")).thenReturn("barberia-la-navaja");
        when(passwordEncoder.encode("claveSegura123")).thenReturn("$2a$10$hashBcrypt");
        when(salonRepository.save(any(Salon.class))).thenAnswer(inv -> {
            Salon s = inv.getArgument(0);
            s.setId(10L);
            return s;
        });
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(20L);
            return u;
        });
        when(servicioJwt.generarToken(any(UsuarioPrincipal.class))).thenReturn("jwt-generado");
        when(servicioJwt.getExpiracionMinutos()).thenReturn(60L);

        RespuestaAuth respuesta = servicioAuth.registrar(solicitud);

        ArgumentCaptor<Salon> salonCaptor = ArgumentCaptor.forClass(Salon.class);
        verify(salonRepository).save(salonCaptor.capture());
        Salon salonGuardado = salonCaptor.getValue();
        assertEquals(Plan.GRATIS, salonGuardado.getPlan());
        assertEquals(10, salonGuardado.getCreditosIa());
        assertEquals("barberia-la-navaja", salonGuardado.getSlug());
        assertNotNull(salonGuardado.getConfiguracion());
        assertEquals(LocalTime.of(8, 0), salonGuardado.getConfiguracion().getHoraApertura());
        assertEquals(LocalTime.of(19, 0), salonGuardado.getConfiguracion().getHoraCierre());
        assertFalse(salonGuardado.getConfiguracion().isAbreDomingo());
        assertEquals(30, salonGuardado.getConfiguracion().getIntervaloMinutos());

        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(usuarioCaptor.capture());
        Usuario usuarioGuardado = usuarioCaptor.getValue();
        assertEquals("carlos@navaja.co", usuarioGuardado.getEmail());
        assertEquals("$2a$10$hashBcrypt", usuarioGuardado.getPasswordHash());
        assertEquals(Rol.DUENO, usuarioGuardado.getRol());
        assertTrue(usuarioGuardado.isActivo());

        assertEquals("jwt-generado", respuesta.token());
        assertEquals("Bearer", respuesta.tipo());
        assertEquals(60L, respuesta.expiraEnMinutos());
        assertEquals(20L, respuesta.usuarioId());
        assertEquals(Rol.DUENO, respuesta.rol());
        assertEquals(10L, respuesta.salonId());
        assertEquals("barberia-la-navaja", respuesta.salonSlug());
    }

    @Test
    void registrarConCorreoDuplicadoDebeLanzarConflicto409() {
        SolicitudRegistro solicitud = new SolicitudRegistro(
                "Salón Sol",
                "Medellín",
                "Cra 43A",
                "3009998877",
                "Ana Gómez",
                " ANA@SOL.CO ",
                "claveSegura123"
        );

        when(usuarioRepository.existsByEmail("ana@sol.co")).thenReturn(true);

        assertThrows(ReglaDeNegocioException.class, () -> servicioAuth.registrar(solicitud));
        verifyNoInteractions(salonRepository, generadorSlug, passwordEncoder, servicioJwt);
    }

    @Test
    void loginExitosoDebeDevolverTokenYDatosDelSalon() {
        Salon salon = new Salon();
        salon.setId(15L);
        salon.setSlug("salon-luna");

        Usuario usuario = new Usuario();
        usuario.setId(30L);
        usuario.setNombre("Laura");
        usuario.setEmail("laura@luna.co");
        usuario.setPasswordHash("$2a$10$hash");
        usuario.setRol(Rol.DUENO);
        usuario.setActivo(true);
        usuario.setSalon(salon);

        when(usuarioRepository.findByEmail("laura@luna.co")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("clave1234", "$2a$10$hash")).thenReturn(true);
        when(servicioJwt.generarToken(any(UsuarioPrincipal.class))).thenReturn("jwt-login");
        when(servicioJwt.getExpiracionMinutos()).thenReturn(60L);

        RespuestaAuth respuesta = servicioAuth.login(new SolicitudLogin(" Laura@Luna.co ", "clave1234"));

        assertEquals("jwt-login", respuesta.token());
        assertEquals("Bearer", respuesta.tipo());
        assertEquals(30L, respuesta.usuarioId());
        assertEquals(Rol.DUENO, respuesta.rol());
        assertEquals(15L, respuesta.salonId());
        assertEquals("salon-luna", respuesta.salonSlug());
    }

    @Test
    void loginConCorreoInexistenteDebeLanzar401ConMensajeGenerico() {
        when(usuarioRepository.findByEmail("nadie@sillon.co")).thenReturn(Optional.empty());

        CredencialesInvalidasException ex = assertThrows(
                CredencialesInvalidasException.class,
                () -> servicioAuth.login(new SolicitudLogin("nadie@sillon.co", "clave1234"))
        );
        assertEquals("Credenciales inválidas", ex.getMessage());
    }

    @Test
    void loginConPasswordIncorrectaDebeLanzar401ConElMismoMensajeGenerico() {
        Usuario usuario = new Usuario();
        usuario.setEmail("laura@luna.co");
        usuario.setPasswordHash("$2a$10$hash");
        usuario.setRol(Rol.DUENO);
        usuario.setActivo(true);

        when(usuarioRepository.findByEmail("laura@luna.co")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("incorrecta", "$2a$10$hash")).thenReturn(false);

        CredencialesInvalidasException ex = assertThrows(
                CredencialesInvalidasException.class,
                () -> servicioAuth.login(new SolicitudLogin("laura@luna.co", "incorrecta"))
        );
        assertEquals("Credenciales inválidas", ex.getMessage());
    }

    @Test
    void loginConUsuarioInactivoDebeLanzar401ConMensajeGenerico() {
        Usuario usuario = new Usuario();
        usuario.setEmail("inactivo@luna.co");
        usuario.setPasswordHash("$2a$10$hash");
        usuario.setRol(Rol.ESTILISTA);
        usuario.setActivo(false);

        when(usuarioRepository.findByEmail("inactivo@luna.co")).thenReturn(Optional.of(usuario));

        CredencialesInvalidasException ex = assertThrows(
                CredencialesInvalidasException.class,
                () -> servicioAuth.login(new SolicitudLogin("inactivo@luna.co", "clave1234"))
        );
        assertEquals("Credenciales inválidas", ex.getMessage());
    }
}
