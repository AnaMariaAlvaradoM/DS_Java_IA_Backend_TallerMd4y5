package com.devsenior.sillon.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.devsenior.sillon.compartido.CredencialesInvalidasException;
import com.devsenior.sillon.compartido.NegocioConfig;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.GeneradorSlug;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.seguridad.JwtServicio;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

class AuthServicioTest {

    private UsuarioRepository usuarioRepository;
    private SalonRepository salonRepository;
    private GeneradorSlug generadorSlug;
    private PasswordEncoder passwordEncoder;
    private JwtServicio jwtServicio;
    private NegocioConfig negocioConfig;
    private Clock relojFijo;

    private AuthServicio authServicio;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        salonRepository = mock(SalonRepository.class);
        generadorSlug = mock(GeneradorSlug.class);
        passwordEncoder = mock(PasswordEncoder.class);
        jwtServicio = mock(JwtServicio.class);
        negocioConfig = new NegocioConfig(10, 300, 200, 2);
        relojFijo = Clock.fixed(Instant.parse("2026-10-20T13:00:00Z"), ZoneId.of("America/Bogota"));

        when(passwordEncoder.encode(anyString())).thenAnswer(inv -> "hash_" + inv.getArgument(0));
        when(jwtServicio.generar(any(Usuario.class))).thenReturn("jwt_simulado");
        when(jwtServicio.getExpiracionMinutos()).thenReturn(1440L);

        authServicio = new AuthServicio(
                usuarioRepository,
                salonRepository,
                generadorSlug,
                passwordEncoder,
                jwtServicio,
                negocioConfig,
                relojFijo
        );
    }

    @Test
    @DisplayName("Registro válido crea salón GRATIS con 10 créditos, horario por defecto, dueño activo y normaliza correo")
    void registrar_datosValidos_creaSalonYDuenoConValoresPorDefecto() {
        RegistroPeticion peticion = new RegistroPeticion(
                "  Barbería La Navaja  ",
                "  Medellín  ",
                "Calle 10 # 43-20",
                "604 555 1234",
                "  Camilo Ríos  ",
                "  CAMILO@Navaja.CO  ",
                "secreta123"
        );

        when(usuarioRepository.existsByEmail("camilo@navaja.co")).thenReturn(false);
        when(generadorSlug.generar("Barbería La Navaja")).thenReturn("barberia-la-navaja");
        when(salonRepository.save(any(Salon.class))).thenAnswer(inv -> {
            Salon s = inv.getArgument(0);
            s.setId(1L);
            return s;
        });
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });

        AuthRespuesta respuesta = authServicio.registrar(peticion);

        assertNotNull(respuesta);
        assertEquals("jwt_simulado", respuesta.token());
        assertEquals("Bearer", respuesta.tipo());
        assertEquals(Rol.DUENO, respuesta.rol());
        assertEquals(1L, respuesta.salonId());
        assertEquals("barberia-la-navaja", respuesta.salonSlug());

        ArgumentCaptor<Salon> salonCaptor = ArgumentCaptor.forClass(Salon.class);
        verify(salonRepository).save(salonCaptor.capture());
        Salon salonGuardado = salonCaptor.getValue();
        assertEquals(Plan.GRATIS, salonGuardado.getPlan());
        assertEquals(10, salonGuardado.getCreditosIa());
        assertEquals(LocalTime.of(8, 0), salonGuardado.getConfiguracion().getHoraApertura());
        assertEquals(LocalTime.of(19, 0), salonGuardado.getConfiguracion().getHoraCierre());
        assertEquals(false, salonGuardado.getConfiguracion().isAbreDomingos());
        assertEquals(30, salonGuardado.getConfiguracion().getIntervaloMinutos());
        assertEquals(LocalDateTime.of(2026, 10, 20, 8, 0, 0), salonGuardado.getFechaCreacion());

        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(usuarioCaptor.capture());
        Usuario duenoGuardado = usuarioCaptor.getValue();
        assertEquals("camilo@navaja.co", duenoGuardado.getEmail());
        assertEquals("hash_secreta123", duenoGuardado.getPassword());
        assertTrue(duenoGuardado.isActivo());
    }

    @Test
    @DisplayName("Registro con correo existente lanza ReglaNegocioException (409) y no guarda salón ni usuario")
    void registrar_correoDuplicado_lanza409() {
        RegistroPeticion peticion = new RegistroPeticion(
                "Barbería La Navaja",
                "Medellín",
                null,
                null,
                "Camilo Ríos",
                "Camilo@Navaja.co",
                "secreta123"
        );

        when(usuarioRepository.existsByEmail("camilo@navaja.co")).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> authServicio.registrar(peticion));
        verify(salonRepository, never()).save(any());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("Login válido normaliza correo y devuelve token JWT")
    void iniciarSesion_credencialesValidas_exito() {
        Salon salon = new Salon();
        salon.setId(1L);
        salon.setSlug("barberia-la-navaja");

        Usuario usuario = new Usuario();
        usuario.setId(10L);
        usuario.setNombre("Camilo Ríos");
        usuario.setEmail("camilo@navaja.co");
        usuario.setPassword("hash_secreta123");
        usuario.setRol(Rol.DUENO);
        usuario.setActivo(true);
        usuario.setSalon(salon);

        when(usuarioRepository.findByEmail("camilo@navaja.co")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("secreta123", "hash_secreta123")).thenReturn(true);

        AuthRespuesta respuesta = authServicio.iniciarSesion(new LoginPeticion("  CAMILO@navaja.co ", "secreta123"));

        assertEquals("jwt_simulado", respuesta.token());
        assertEquals(10L, respuesta.usuarioId());
        assertEquals(Rol.DUENO, respuesta.rol());
    }

    @Test
    @DisplayName("Login con correo inexistente, contraseña incorrecta o cuenta inactiva responde 401 con idéntico mensaje genérico")
    void iniciarSesion_fallosDeAutenticacion_responden401ConMensajeGenerico() {
        Salon salon = new Salon();
        salon.setId(1L);
        salon.setSlug("barberia-la-navaja");

        Usuario activo = new Usuario();
        activo.setEmail("camilo@navaja.co");
        activo.setPassword("hash_secreta123");
        activo.setActivo(true);
        activo.setSalon(salon);

        Usuario inactivo = new Usuario();
        inactivo.setEmail("inactivo@navaja.co");
        inactivo.setPassword("hash_secreta123");
        inactivo.setActivo(false);
        inactivo.setSalon(salon);

        when(usuarioRepository.findByEmail("noexiste@navaja.co")).thenReturn(Optional.empty());
        when(usuarioRepository.findByEmail("camilo@navaja.co")).thenReturn(Optional.of(activo));
        when(usuarioRepository.findByEmail("inactivo@navaja.co")).thenReturn(Optional.of(inactivo));
        when(passwordEncoder.matches("mala", "hash_secreta123")).thenReturn(false);
        when(passwordEncoder.matches("secreta123", "hash_secreta123")).thenReturn(true);

        CredencialesInvalidasException exCorreo = assertThrows(CredencialesInvalidasException.class,
                () -> authServicio.iniciarSesion(new LoginPeticion("noexiste@navaja.co", "secreta123")));
        CredencialesInvalidasException exClave = assertThrows(CredencialesInvalidasException.class,
                () -> authServicio.iniciarSesion(new LoginPeticion("camilo@navaja.co", "mala")));
        CredencialesInvalidasException exInactivo = assertThrows(CredencialesInvalidasException.class,
                () -> authServicio.iniciarSesion(new LoginPeticion("inactivo@navaja.co", "secreta123")));

        assertEquals(exCorreo.getMessage(), exClave.getMessage());
        assertEquals(exCorreo.getMessage(), exInactivo.getMessage());
    }
}
