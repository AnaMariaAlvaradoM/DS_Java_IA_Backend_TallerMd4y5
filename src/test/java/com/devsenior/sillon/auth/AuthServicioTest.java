package com.devsenior.sillon.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.AdditionalAnswers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.devsenior.sillon.compartido.CredencialesInvalidasException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.GeneradorSlug;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.seguridad.JwtServicio;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class AuthServicioTest {

    /** 1:00 a. m. en UTC: en Colombia todavía son las 8:00 p. m. del día anterior. */
    private static final Clock RELOJ =
            Clock.fixed(Instant.parse("2026-10-21T01:00:00Z"), ZoneId.of("America/Bogota"));

    @Mock
    private SalonRepository salonRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    /** Costo 4, el mínimo de BCrypt, para que las pruebas sean rápidas. */
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    private AuthServicio authServicio;

    @BeforeEach
    void preparar() {
        JwtServicio jwtServicio = new JwtServicio("texto-de-prueba-con-mas-de-32-caracteres", 120, RELOJ);
        authServicio = new AuthServicio(salonRepository, usuarioRepository, new GeneradorSlug(salonRepository),
                passwordEncoder, jwtServicio, RELOJ, 10);
    }

    @Test
    void elRegistroCreaElSalonYSuDuenoConLaPasswordCifrada() {
        when(salonRepository.save(any())).then(AdditionalAnswers.returnsFirstArg());
        when(usuarioRepository.save(any())).then(AdditionalAnswers.returnsFirstArg());

        AuthRespuesta respuesta = authServicio.registrar(registro());

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(guardado.capture());
        Usuario dueno = guardado.getValue();
        assertThat(dueno.getPassword()).isNotEqualTo("secreta123");
        assertThat(passwordEncoder.matches("secreta123", dueno.getPassword())).isTrue();
        assertThat(dueno.getSalon().getPlan()).isEqualTo(Plan.GRATIS);
        assertThat(dueno.getSalon().getCreditosIa()).isEqualTo(10);
        assertThat(dueno.getSalon().getFechaCreacion()).isEqualTo(LocalDateTime.of(2026, 10, 20, 20, 0));
        assertThat(respuesta.token()).isNotBlank();
        assertThat(respuesta.tipo()).isEqualTo("Bearer");
        assertThat(respuesta.expiraEnMinutos()).isEqualTo(120);
        assertThat(respuesta.rol()).isEqualTo(Rol.DUENO);
        assertThat(respuesta.salonSlug()).isEqualTo("barberia-la-navaja");
    }

    @Test
    void unCorreoRepetidoNoCreaNada() {
        when(usuarioRepository.existsByEmail("camilo@navaja.co")).thenReturn(true);
        RegistroPeticion peticion = registro();

        assertThatThrownBy(() -> authServicio.registrar(peticion)).isInstanceOf(ReglaNegocioException.class);

        verify(salonRepository, never()).save(any());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void elLoginCorrectoDevuelveUnToken() {
        when(usuarioRepository.findByEmail("camilo@navaja.co")).thenReturn(Optional.of(camilo()));

        assertThat(authServicio.iniciarSesion(new LoginPeticion(" CAMILO@navaja.co", "secreta123")).token())
                .isNotBlank();
    }

    @Test
    void elMensajeEsElMismoSiFallaElCorreoOLaPassword() {
        when(usuarioRepository.findByEmail("camilo@navaja.co")).thenReturn(Optional.of(camilo()));
        when(usuarioRepository.findByEmail("nadie@navaja.co")).thenReturn(Optional.empty());

        Throwable fallaPassword = catchThrowable(
                () -> authServicio.iniciarSesion(new LoginPeticion("camilo@navaja.co", "incorrecta")));
        Throwable fallaCorreo = catchThrowable(
                () -> authServicio.iniciarSesion(new LoginPeticion("nadie@navaja.co", "secreta123")));

        assertThat(fallaPassword).isInstanceOf(CredencialesInvalidasException.class);
        assertThat(fallaCorreo).isInstanceOf(CredencialesInvalidasException.class)
                .hasMessage(fallaPassword.getMessage());
    }

    @Test
    void unUsuarioInactivoNoPuedeIniciarSesion() {
        Usuario inactivo = camilo();
        inactivo.setActivo(false);
        when(usuarioRepository.findByEmail("camilo@navaja.co")).thenReturn(Optional.of(inactivo));
        LoginPeticion peticion = new LoginPeticion("camilo@navaja.co", "secreta123");

        assertThatThrownBy(() -> authServicio.iniciarSesion(peticion))
                .isInstanceOf(CredencialesInvalidasException.class);
    }

    private static RegistroPeticion registro() {
        return new RegistroPeticion("Barbería La Navaja", "Medellín", "Calle 10 # 43-20", "604 555 1234",
                "Camilo Ríos", "camilo@navaja.co", "secreta123");
    }

    private Usuario camilo() {
        Salon salon = new Salon("Barbería La Navaja", "barberia-la-navaja", "Medellín", "Calle 10 # 43-20",
                "6045551234", 10, LocalDateTime.of(2026, 10, 20, 10, 0));
        return new Usuario("Camilo Ríos", "camilo@navaja.co", passwordEncoder.encode("secreta123"), Rol.DUENO, salon);
    }
}
