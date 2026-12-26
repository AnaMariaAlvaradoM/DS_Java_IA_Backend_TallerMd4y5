package com.devsenior.sillon.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.AdditionalAnswers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;

@ExtendWith(MockitoExtension.class)
class EstilistaServicioTest {

    private static final Long SALON_ID = 1L;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private SalonRepository salonRepository;

    @Mock
    private ServicioRepository servicioRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final Salon salon = new Salon("Barbería La Navaja", "barberia-la-navaja", "Medellín", "Calle 10 # 43-20",
            "6045551234", 10, LocalDateTime.of(2026, 10, 20, 10, 0));
    private final Servicio corte = new Servicio("Corte clásico", null, 45, 35000, true, salon);
    private final Servicio barba = new Servicio("Arreglo de barba", null, 30, 20000, true, salon);

    private EstilistaServicio estilistaServicio;

    @BeforeEach
    void preparar() {
        estilistaServicio = new EstilistaServicio(usuarioRepository, salonRepository, servicioRepository,
                passwordEncoder, 2);
        when(salonRepository.buscarConBloqueo(SALON_ID)).thenReturn(Optional.of(salon));
    }

    @Test
    void creaElEstilistaConSusServiciosYLaPasswordCifrada() {
        when(usuarioRepository.countBySalonIdAndRol(SALON_ID, Rol.ESTILISTA)).thenReturn(1L);
        when(servicioRepository.findByIdInAndSalonIdOrderById(Set.of(7L, 8L), SALON_ID))
                .thenReturn(List.of(corte, barba));
        when(usuarioRepository.save(any())).then(AdditionalAnswers.returnsFirstArg());

        EstilistaRespuesta respuesta = estilistaServicio.crear(SALON_ID, mateo(7L, 8L));

        assertThat(respuesta.servicios()).containsExactly("Arreglo de barba", "Corte clásico");
        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(guardado.capture());
        assertThat(guardado.getValue().getRol()).isEqualTo(Rol.ESTILISTA);
        assertThat(guardado.getValue().getSalon()).isSameAs(salon);
        assertThat(passwordEncoder.matches("mateo12345", guardado.getValue().getPassword())).isTrue();
    }

    @Test
    void elLimiteDelPlanSeRevisaPrimero() {
        when(usuarioRepository.countBySalonIdAndRol(SALON_ID, Rol.ESTILISTA)).thenReturn(2L);
        EstilistaPeticion peticion = mateo(7L);

        assertThatThrownBy(() -> estilistaServicio.crear(SALON_ID, peticion))
                .isInstanceOf(PagoRequeridoException.class);

        verify(usuarioRepository, never()).existsByEmail(any());
        verifyNoInteractions(servicioRepository);
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void elCorreoSeRevisaAntesQueLosServicios() {
        when(usuarioRepository.existsByEmail("mateo@navaja.co")).thenReturn(true);
        EstilistaPeticion peticion = mateo(7L);

        assertThatThrownBy(() -> estilistaServicio.crear(SALON_ID, peticion))
                .isInstanceOf(ReglaNegocioException.class);

        verifyNoInteractions(servicioRepository);
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void unServicioDeOtroSalonNoCreaLaCuenta() {
        when(servicioRepository.findByIdInAndSalonIdOrderById(Set.of(7L, 99L), SALON_ID)).thenReturn(List.of(corte));
        EstilistaPeticion peticion = mateo(7L, 99L);

        assertThatThrownBy(() -> estilistaServicio.crear(SALON_ID, peticion))
                .isInstanceOf(NoEncontradoException.class);

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void elPlanProNoTieneLimite() {
        salon.setPlan(Plan.PRO);
        when(servicioRepository.findByIdInAndSalonIdOrderById(Set.of(7L), SALON_ID)).thenReturn(List.of(corte));
        when(usuarioRepository.save(any())).then(AdditionalAnswers.returnsFirstArg());

        assertThat(estilistaServicio.crear(SALON_ID, mateo(7L)).nombre()).isEqualTo("Mateo Gil");

        verify(usuarioRepository, never()).countBySalonIdAndRol(any(), any());
    }

    @Test
    void unServicioRepetidoSeGuardaUnaSolaVez() {
        when(servicioRepository.findByIdInAndSalonIdOrderById(Set.of(7L), SALON_ID)).thenReturn(List.of(corte));
        when(usuarioRepository.save(any())).then(AdditionalAnswers.returnsFirstArg());

        assertThat(estilistaServicio.crear(SALON_ID, mateo(7L, 7L)).servicios()).containsExactly("Corte clásico");
    }

    private static EstilistaPeticion mateo(Long... servicioIds) {
        return new EstilistaPeticion("Mateo Gil", "Mateo@Navaja.co", "mateo12345", List.of(servicioIds));
    }
}
