package com.devsenior.sillon.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;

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
                passwordEncoder, new EstilistaMapper(), 2);
    }

    @Test
    void rechazaTercerEstilistaGratisAntesDeValidarCorreoServicios() {
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon(Plan.GRATIS)));
        when(usuarioRepository.countBySalonIdAndRol(1L, Rol.ESTILISTA)).thenReturn(2L);

        PagoRequeridoException ex = assertThrows(PagoRequeridoException.class,
                () -> estilistaService.crear(1L, request("mateo@correo.com", List.of(10L))));

        assertEquals(402, ex.getCodigo());
        verify(usuarioRepository, never()).existsByEmail(anyString());
        verify(servicioRepository, never()).findByIdInAndSalonId(anyCollection(), anyLong());
        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
    }

    @Test
    void creaTercerEstilistaEnPro() {
        Salon salon = salon(Plan.PRO);
        Servicio corte = servicio(salon, "Corte");
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(usuarioRepository.existsByEmail("mateo@correo.com")).thenReturn(false);
        when(servicioRepository.findByIdInAndSalonId(anyCollection(), eq(1L)))
                .thenReturn(List.of(corte));
        when(passwordEncoder.encode("secreta123")).thenReturn("hash");
        when(usuarioRepository.saveAndFlush(any(Usuario.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        EstilistaResponse respuesta = estilistaService.crear(1L,
                request("mateo@correo.com", List.of(10L)));

        assertEquals("Mateo", respuesta.nombre());
        assertEquals("mateo@correo.com", respuesta.email());
        verify(usuarioRepository).saveAndFlush(any(Usuario.class));
    }

    @Test
    void rechazaCorreoDuplicadoAntesDeBuscarServicios() {
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon(Plan.GRATIS)));
        when(usuarioRepository.countBySalonIdAndRol(1L, Rol.ESTILISTA)).thenReturn(1L);
        when(usuarioRepository.existsByEmail("mateo@correo.com")).thenReturn(true);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> estilistaService.crear(1L, request(" Mateo@Correo.COM ", List.of(10L))));

        assertEquals(409, ex.getCodigo());
        verify(servicioRepository, never()).findByIdInAndSalonId(anyCollection(), anyLong());
        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
    }

    @Test
    void rechazaServicioDeOtroSalonCon404() {
        Salon salon = salon(Plan.GRATIS);
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(usuarioRepository.countBySalonIdAndRol(1L, Rol.ESTILISTA)).thenReturn(0L);
        when(usuarioRepository.existsByEmail("mateo@correo.com")).thenReturn(false);
        when(servicioRepository.findByIdInAndSalonId(anyCollection(), eq(1L)))
                .thenReturn(List.of(servicio(salon, "Corte")));

        NoEncontradoException ex = assertThrows(NoEncontradoException.class,
                () -> estilistaService.crear(1L, request("mateo@correo.com", List.of(10L, 20L))));

        assertEquals(404, ex.getCodigo());
        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
    }

    @Test
    void creaEstilistaConServiciosDelSalonSinExponerPassword() {
        Salon salon = salon(Plan.GRATIS);
        Servicio corte = servicio(salon, "Corte clásico");
        Servicio barba = servicio(salon, "Arreglo de barba");
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));
        when(usuarioRepository.countBySalonIdAndRol(1L, Rol.ESTILISTA)).thenReturn(0L);
        when(usuarioRepository.existsByEmail("mateo@correo.com")).thenReturn(false);
        when(servicioRepository.findByIdInAndSalonId(anyCollection(), eq(1L)))
                .thenReturn(List.of(corte, barba));
        when(passwordEncoder.encode("secreta123")).thenReturn("hash");
        when(usuarioRepository.saveAndFlush(any(Usuario.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        EstilistaResponse respuesta = estilistaService.crear(1L,
                new EstilistaRequest("  Mateo  ", " Mateo@Correo.COM ", "secreta123", List.of(10L, 20L)));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).saveAndFlush(captor.capture());
        Usuario guardado = captor.getValue();
        assertEquals("Mateo", guardado.getNombre());
        assertEquals("mateo@correo.com", guardado.getEmail());
        assertEquals("hash", guardado.getPassword());
        assertEquals(Rol.ESTILISTA, guardado.getRol());
        assertTrue(guardado.isActivo());
        assertSame(salon, guardado.getSalon());
        assertEquals(2, guardado.getServicios().size());

        assertEquals("Mateo", respuesta.nombre());
        assertEquals("mateo@correo.com", respuesta.email());
        assertEquals(List.of("Arreglo de barba", "Corte clásico"), respuesta.servicios());
    }

    @Test
    void listaEstilistasDelSalonConNombresDeServicios() {
        Salon salon = salon(Plan.GRATIS);
        Usuario mateo = new Usuario("Mateo", "mateo@correo.com", "hash", Rol.ESTILISTA, true, salon);
        mateo.setServicios(Set.of(servicio(salon, "Corte")));
        when(usuarioRepository.findBySalonIdAndRolOrderByNombreAsc(1L, Rol.ESTILISTA))
                .thenReturn(List.of(mateo));

        List<EstilistaResponse> respuesta = estilistaService.listar(1L);

        assertEquals(1, respuesta.size());
        assertEquals("Mateo", respuesta.get(0).nombre());
        assertEquals(List.of("Corte"), respuesta.get(0).servicios());
    }

    private Salon salon(Plan plan) {
        return new Salon("Barbería", "barberia", "Bogotá", "Calle 1", "3001234567",
                plan, 10, ConfiguracionSalon.porDefecto(),
                LocalDateTime.of(2026, 10, 20, 10, 30, 0));
    }

    private Servicio servicio(Salon salon, String nombre) {
        return new Servicio(salon, nombre, null, 45, 35000, true);
    }

    private EstilistaRequest request(String email, List<Long> servicioIds) {
        return new EstilistaRequest("Mateo", email, "secreta123", servicioIds);
    }
}
