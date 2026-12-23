package com.devsenior.sillon.usuario.service;

import com.devsenior.sillon.compartido.excepcion.PagoRequeridoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.salon.model.Plan;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import com.devsenior.sillon.servicio.model.Servicio;
import com.devsenior.sillon.servicio.repository.ServicioRepository;
import com.devsenior.sillon.usuario.dto.RespuestaEstilista;
import com.devsenior.sillon.usuario.dto.SolicitudEstilista;
import com.devsenior.sillon.usuario.mapper.EstilistaMapper;
import com.devsenior.sillon.usuario.model.Rol;
import com.devsenior.sillon.usuario.model.Usuario;
import com.devsenior.sillon.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
    void configurar() {
        estilistaService = new EstilistaService(
                usuarioRepository,
                salonRepository,
                servicioRepository,
                passwordEncoder,
                new EstilistaMapper(),
                2
        );
    }

    @Test
    void crearEstilistaDentroDelLimiteGratisDebeGuardarYRetornarNombresDeServicios() {
        Salon salon = crearSalon(10L, Plan.GRATIS);
        Servicio corte = crearServicio(1L, "Corte");
        Servicio barba = crearServicio(2L, "Barba");

        when(salonRepository.findById(10L)).thenReturn(Optional.of(salon));
        when(usuarioRepository.countBySalonIdAndRol(10L, Rol.ESTILISTA)).thenReturn(1L);
        when(usuarioRepository.existsByEmail("ana@navaja.co")).thenReturn(false);
        when(servicioRepository.findByIdInAndSalonId(anyCollection(), eq(10L))).thenReturn(List.of(corte, barba));
        when(passwordEncoder.encode("ClaveSegura1")).thenReturn("hash_bcrypt");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(50L);
            return u;
        });

        SolicitudEstilista solicitud = new SolicitudEstilista(
                "Ana Gómez",
                "ANA@NAVAJA.CO",
                "ClaveSegura1",
                List.of(1L, 2L)
        );

        RespuestaEstilista respuesta = estilistaService.crear(10L, solicitud);

        assertEquals(50L, respuesta.id());
        assertEquals("Ana Gómez", respuesta.nombre());
        assertEquals("ana@navaja.co", respuesta.email());
        assertTrue(respuesta.activo());
        assertEquals(List.of("Barba", "Corte"), respuesta.servicios());
    }

    @Test
    void crearTercerEstilistaEnPlanGratisDebeLanzar402() {
        Salon salon = crearSalon(10L, Plan.GRATIS);
        when(salonRepository.findById(10L)).thenReturn(Optional.of(salon));
        when(usuarioRepository.countBySalonIdAndRol(10L, Rol.ESTILISTA)).thenReturn(2L);

        SolicitudEstilista solicitud = new SolicitudEstilista("Luis", "luis@navaja.co", "Clave1234", List.of(1L));

        assertThrows(PagoRequeridoException.class, () -> estilistaService.crear(10L, solicitud));
        verify(usuarioRepository, never()).existsByEmail(any());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void crearEstilistaEnPlanProNoTieneLimite() {
        Salon salon = crearSalon(10L, Plan.PRO);
        Servicio corte = crearServicio(1L, "Corte");

        when(salonRepository.findById(10L)).thenReturn(Optional.of(salon));
        when(usuarioRepository.existsByEmail("pro@navaja.co")).thenReturn(false);
        when(servicioRepository.findByIdInAndSalonId(anyCollection(), eq(10L))).thenReturn(List.of(corte));
        when(passwordEncoder.encode("Clave1234")).thenReturn("hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(51L);
            return u;
        });

        SolicitudEstilista solicitud = new SolicitudEstilista("Pro", "pro@navaja.co", "Clave1234", List.of(1L));
        RespuestaEstilista respuesta = estilistaService.crear(10L, solicitud);

        assertEquals(51L, respuesta.id());
        verify(usuarioRepository, never()).countBySalonIdAndRol(any(), any());
    }

    @Test
    void crearEstilistaConCorreoDuplicadoDebeLanzar409() {
        Salon salon = crearSalon(10L, Plan.GRATIS);
        when(salonRepository.findById(10L)).thenReturn(Optional.of(salon));
        when(usuarioRepository.countBySalonIdAndRol(10L, Rol.ESTILISTA)).thenReturn(0L);
        when(usuarioRepository.existsByEmail("duplicado@navaja.co")).thenReturn(true);

        SolicitudEstilista solicitud = new SolicitudEstilista("Luis", "duplicado@navaja.co", "Clave1234", List.of(1L));

        assertThrows(ReglaDeNegocioException.class, () -> estilistaService.crear(10L, solicitud));
        verify(servicioRepository, never()).findByIdInAndSalonId(anyCollection(), any());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void crearEstilistaConServicioDeOtroSalonDebeLanzar404() {
        Salon salon = crearSalon(10L, Plan.GRATIS);
        Servicio corte = crearServicio(1L, "Corte");

        when(salonRepository.findById(10L)).thenReturn(Optional.of(salon));
        when(usuarioRepository.countBySalonIdAndRol(10L, Rol.ESTILISTA)).thenReturn(0L);
        when(usuarioRepository.existsByEmail("ana@navaja.co")).thenReturn(false);
        when(servicioRepository.findByIdInAndSalonId(anyCollection(), eq(10L))).thenReturn(List.of(corte));

        SolicitudEstilista solicitud = new SolicitudEstilista("Ana", "ana@navaja.co", "Clave1234", List.of(1L, 99L));

        assertThrows(RecursoNoEncontradoException.class, () -> estilistaService.crear(10L, solicitud));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void listarDebeDevolverEstilistasDelSalonConNombresDeServicios() {
        Salon salon = crearSalon(10L, Plan.GRATIS);
        Usuario estilista = new Usuario();
        estilista.setId(7L);
        estilista.setNombre("Ana");
        estilista.setEmail("ana@navaja.co");
        estilista.setRol(Rol.ESTILISTA);
        estilista.setActivo(true);
        estilista.setSalon(salon);
        estilista.setServicios(Set.of(crearServicio(1L, "Corte"), crearServicio(2L, "Barba")));

        when(usuarioRepository.findBySalonIdAndRolOrderByNombreAsc(10L, Rol.ESTILISTA)).thenReturn(List.of(estilista));

        List<RespuestaEstilista> resultado = estilistaService.listar(10L);

        assertEquals(1, resultado.size());
        assertEquals("Ana", resultado.get(0).nombre());
        assertEquals(List.of("Barba", "Corte"), resultado.get(0).servicios());
    }

    private Salon crearSalon(Long id, Plan plan) {
        Salon salon = new Salon();
        salon.setId(id);
        salon.setNombre("Barbería La Navaja");
        salon.setPlan(plan);
        return salon;
    }

    private Servicio crearServicio(Long id, String nombre) {
        Servicio servicio = new Servicio();
        servicio.setId(id);
        servicio.setNombre(nombre);
        return servicio;
    }
}
