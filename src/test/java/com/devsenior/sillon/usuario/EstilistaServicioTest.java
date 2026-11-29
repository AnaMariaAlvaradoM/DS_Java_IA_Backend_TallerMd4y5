package com.devsenior.sillon.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;

class EstilistaServicioTest {

    private UsuarioRepository usuarioRepository;
    private SalonRepository salonRepository;
    private ServicioRepository servicioRepository;
    private PasswordEncoder passwordEncoder;
    private EstilistaServicio servicio;

    private Salon salonGratis;
    private Servicio corte;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        salonRepository = mock(SalonRepository.class);
        servicioRepository = mock(ServicioRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        servicio = new EstilistaServicio(usuarioRepository, salonRepository, servicioRepository,
                passwordEncoder);

        salonGratis = new Salon();
        salonGratis.setId(1L);
        salonGratis.setNombre("Barberia Central");
        salonGratis.setPlan(Plan.GRATIS);

        corte = new Servicio();
        corte.setId(10L);
        corte.setNombre("Corte");
        corte.setActivo(true);
    }

    @Test
    void planGratisConDosEstilistasNoPermiteElTercero() {
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salonGratis));
        when(usuarioRepository.countBySalonIdAndRol(1L, Rol.ESTILISTA)).thenReturn(2L);

        PagoRequeridoException excepcion = assertThrows(PagoRequeridoException.class,
                () -> servicio.crear(1L, solicitud()));
        assertTrue(excepcion.getMessage().contains("PRO"));
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void planProPermiteElTercerEstilista() {
        Salon salonPro = new Salon();
        salonPro.setId(1L);
        salonPro.setNombre("Barberia Central");
        salonPro.setPlan(Plan.PRO);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salonPro));
        when(usuarioRepository.countBySalonIdAndRol(1L, Rol.ESTILISTA)).thenReturn(2L);
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(corte));
        when(usuarioRepository.existsByEmail("sara@barberia.com")).thenReturn(false);
        when(passwordEncoder.encode("clave1234")).thenReturn("hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> {
            Usuario guardado = invocacion.getArgument(0);
            guardado.setId(7L);
            return guardado;
        });

        EstilistaRespuesta respuesta = servicio.crear(1L, solicitud());

        assertEquals(7L, respuesta.id());
        assertEquals("Sara", respuesta.nombre());
        assertTrue(respuesta.activo());
        assertEquals(List.of("Corte"), respuesta.servicios());
    }

    @Test
    void planGratisDebajoDelLimitePermiteCrear() {
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salonGratis));
        when(usuarioRepository.countBySalonIdAndRol(1L, Rol.ESTILISTA)).thenReturn(1L);
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(corte));
        when(usuarioRepository.existsByEmail("sara@barberia.com")).thenReturn(false);
        when(passwordEncoder.encode("clave1234")).thenReturn("hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> {
            Usuario guardado = invocacion.getArgument(0);
            guardado.setId(8L);
            return guardado;
        });

        EstilistaRespuesta respuesta = servicio.crear(1L, solicitud());

        assertEquals(8L, respuesta.id());
        assertEquals(List.of("Corte"), respuesta.servicios());
    }

    @Test
    void correoExistenteSeRechaza() {
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salonGratis));
        when(usuarioRepository.countBySalonIdAndRol(1L, Rol.ESTILISTA)).thenReturn(0L);
        when(servicioRepository.findByIdAndSalonId(10L, 1L)).thenReturn(Optional.of(corte));
        when(usuarioRepository.existsByEmail("sara@barberia.com")).thenReturn(true);

        ReglaNegocioException excepcion = assertThrows(ReglaNegocioException.class,
                () -> servicio.crear(1L, solicitud()));
        assertTrue(excepcion.getMessage().contains("correo"));
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    private static EstilistaSolicitud solicitud() {
        return new EstilistaSolicitud("Sara", "sara@barberia.com", "clave1234", List.of(10L));
    }
}
