package com.devsenior.sillon.usuario;

import static com.devsenior.sillon.DatosDePrueba.CORTE_ID;
import static com.devsenior.sillon.DatosDePrueba.NEGOCIO;
import static com.devsenior.sillon.DatosDePrueba.SALON_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.devsenior.sillon.DatosDePrueba;
import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.dto.EstilistaDTO;
import com.devsenior.sillon.usuario.dto.EstilistaRequest;

@ExtendWith(MockitoExtension.class)
class EstilistaServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private SalonRepository salonRepository;
    @Mock
    private ServicioRepository servicioRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    private EstilistaService estilistaService;

    @BeforeEach
    void setUp() {
        estilistaService = new EstilistaService(usuarioRepository, salonRepository, servicioRepository,
                passwordEncoder, new UsuarioMapper(), NEGOCIO);
    }

    @Test
    void crear_tercerEstilistaEnPlanGratis_responde402SinGuardar() {
        when(salonRepository.findById(SALON_ID)).thenReturn(Optional.of(DatosDePrueba.salon(Plan.GRATIS, 10)));
        when(usuarioRepository.countBySalonIdAndRol(SALON_ID, Rol.ESTILISTA)).thenReturn(2L);

        assertThrows(PagoRequeridoException.class, () -> estilistaService.crear(SALON_ID, luis()));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void crear_tercerEstilistaEnPlanPro_seCrea() {
        Salon salon = DatosDePrueba.salon(Plan.PRO, 310);
        when(salonRepository.findById(SALON_ID)).thenReturn(Optional.of(salon));
        when(usuarioRepository.existsByEmail("luis@navaja.co")).thenReturn(false);
        when(servicioRepository.findByIdInAndSalonId(anyCollection(), any()))
                .thenReturn(List.of(DatosDePrueba.corte(salon)));
        when(passwordEncoder.encode("luis123456")).thenReturn("hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        EstilistaDTO luis = estilistaService.crear(SALON_ID, luis());

        assertEquals("luis@navaja.co", luis.email());
        assertEquals(List.of("Corte clásico"), luis.servicios());
        verify(usuarioRepository, never()).countBySalonIdAndRol(any(), any());
    }

    @Test
    void crear_correoRepetido_responde409() {
        when(salonRepository.findById(SALON_ID)).thenReturn(Optional.of(DatosDePrueba.salon(Plan.GRATIS, 10)));
        when(usuarioRepository.countBySalonIdAndRol(SALON_ID, Rol.ESTILISTA)).thenReturn(0L);
        when(usuarioRepository.existsByEmail("luis@navaja.co")).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> estilistaService.crear(SALON_ID, luis()));
    }

    @Test
    void crear_servicioDeOtroSalon_responde404() {
        when(salonRepository.findById(SALON_ID)).thenReturn(Optional.of(DatosDePrueba.salon(Plan.GRATIS, 10)));
        when(usuarioRepository.countBySalonIdAndRol(SALON_ID, Rol.ESTILISTA)).thenReturn(0L);
        when(usuarioRepository.existsByEmail("luis@navaja.co")).thenReturn(false);
        when(passwordEncoder.encode("luis123456")).thenReturn("hash");
        when(servicioRepository.findByIdInAndSalonId(anyCollection(), any())).thenReturn(List.of());

        assertThrows(RecursoNoEncontradoException.class, () -> estilistaService.crear(SALON_ID, luis()));
        verify(usuarioRepository, never()).save(any());
    }

    private EstilistaRequest luis() {
        return new EstilistaRequest("Luis Pérez", " Luis@Navaja.co ", "luis123456", List.of(CORTE_ID));
    }
}
