package com.devsenior.sillon.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.compartido.excepcion.PagoRequeridoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.dto.EstilistaRequest;
import com.devsenior.sillon.usuario.dto.EstilistaResponse;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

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
    void creaEstilistaExitosamenteCuandoCumpleValidaciones() {
        Salon salon = crearSalon(1L, Plan.GRATIS);
        Servicio corte = crearServicio(10L, "Corte", salon);
        Servicio barba = crearServicio(11L, "Barba", salon);

        when(salonRepository.findById(1L)).thenReturn(java.util.Optional.of(salon));
        when(usuarioRepository.countBySalonIdAndRol(1L, Rol.ESTILISTA)).thenReturn(1L);
        when(usuarioRepository.existsByEmail("ana@salon.co")).thenReturn(false);
        when(servicioRepository.findByIdInAndSalonId(Set.of(10L, 11L), 1L)).thenReturn(List.of(corte, barba));
        when(passwordEncoder.encode("clave1234")).thenReturn("$2a$10$hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(5L);
            return u;
        });

        EstilistaRequest request = new EstilistaRequest(
                "  Ana Pérez  ",
                "  ANA@Salon.CO  ",
                "clave1234",
                List.of(10L, 11L, 10L)
        );

        EstilistaResponse respuesta = estilistaService.crear(1L, request);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario guardado = captor.getValue();

        assertEquals("Ana Pérez", guardado.getNombre());
        assertEquals("ana@salon.co", guardado.getEmail());
        assertEquals("$2a$10$hash", guardado.getPassword());
        assertEquals(Rol.ESTILISTA, guardado.getRol());
        assertTrue(guardado.isActivo());
        assertEquals(2, guardado.getServicios().size());

        assertEquals(5L, respuesta.id());
        assertEquals("Ana Pérez", respuesta.nombre());
        assertEquals("ana@salon.co", respuesta.email());
        assertTrue(respuesta.activo());
        assertEquals(List.of("Corte", "Barba"), respuesta.servicios());
    }

    @Test
    void bloqueaCon402TercerEstilistaEnPlanGratis() {
        Salon salon = crearSalon(1L, Plan.GRATIS);
        when(salonRepository.findById(1L)).thenReturn(java.util.Optional.of(salon));
        when(usuarioRepository.countBySalonIdAndRol(1L, Rol.ESTILISTA)).thenReturn(2L);

        EstilistaRequest request = new EstilistaRequest("Luis", "luis@salon.co", "clave1234", List.of(10L));

        assertThrows(PagoRequeridoException.class, () -> estilistaService.crear(1L, request));
        verify(usuarioRepository, never()).existsByEmail(anyString());
        verify(servicioRepository, never()).findByIdInAndSalonId(anyCollection(), any());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void permiteCrearTercerEstilistaEnPlanPro() {
        Salon salon = crearSalon(1L, Plan.PRO);
        Servicio corte = crearServicio(10L, "Corte", salon);

        when(salonRepository.findById(1L)).thenReturn(java.util.Optional.of(salon));
        when(usuarioRepository.existsByEmail("luis@salon.co")).thenReturn(false);
        when(servicioRepository.findByIdInAndSalonId(Set.of(10L), 1L)).thenReturn(List.of(corte));
        when(passwordEncoder.encode("clave1234")).thenReturn("$2a$10$hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(8L);
            return u;
        });

        EstilistaRequest request = new EstilistaRequest("Luis", "luis@salon.co", "clave1234", List.of(10L));

        EstilistaResponse respuesta = estilistaService.crear(1L, request);

        assertEquals(8L, respuesta.id());
        assertEquals(List.of("Corte"), respuesta.servicios());
        verify(usuarioRepository, never()).countBySalonIdAndRol(1L, Rol.ESTILISTA);
    }

    @Test
    void lanza409ConCorreoDuplicadoAntesDeValidarServicios() {
        Salon salon = crearSalon(1L, Plan.GRATIS);
        when(salonRepository.findById(1L)).thenReturn(java.util.Optional.of(salon));
        when(usuarioRepository.countBySalonIdAndRol(1L, Rol.ESTILISTA)).thenReturn(0L);
        when(usuarioRepository.existsByEmail("duplicado@salon.co")).thenReturn(true);

        EstilistaRequest request = new EstilistaRequest("Luis", "duplicado@salon.co", "clave1234", List.of(999L));

        assertThrows(ConflictoException.class, () -> estilistaService.crear(1L, request));
        verify(servicioRepository, never()).findByIdInAndSalonId(anyCollection(), any());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void lanza404SiAlgunServicioEsDeOtroSalonONoExiste() {
        Salon salon = crearSalon(1L, Plan.GRATIS);
        Servicio corte = crearServicio(10L, "Corte", salon);

        when(salonRepository.findById(1L)).thenReturn(java.util.Optional.of(salon));
        when(usuarioRepository.countBySalonIdAndRol(1L, Rol.ESTILISTA)).thenReturn(1L);
        when(usuarioRepository.existsByEmail("luis@salon.co")).thenReturn(false);
        when(servicioRepository.findByIdInAndSalonId(Set.of(10L, 99L), 1L)).thenReturn(List.of(corte));

        EstilistaRequest request = new EstilistaRequest("Luis", "luis@salon.co", "clave1234", List.of(10L, 99L));

        assertThrows(RecursoNoEncontradoException.class, () -> estilistaService.crear(1L, request));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void listaEstilistasDelSalon() {
        Salon salon = crearSalon(1L, Plan.GRATIS);
        Servicio corte = crearServicio(10L, "Corte", salon);

        Usuario estilista = new Usuario();
        estilista.setId(4L);
        estilista.setNombre("Sofía");
        estilista.setEmail("sofia@salon.co");
        estilista.setActivo(true);
        estilista.setRol(Rol.ESTILISTA);
        estilista.setSalon(salon);
        estilista.setServicios(Set.of(corte));

        when(usuarioRepository.findBySalonIdAndRol(1L, Rol.ESTILISTA)).thenReturn(List.of(estilista));

        List<EstilistaResponse> lista = estilistaService.listar(1L);

        assertEquals(1, lista.size());
        assertEquals("Sofía", lista.get(0).nombre());
        assertEquals(List.of("Corte"), lista.get(0).servicios());
    }

    private Salon crearSalon(Long id, Plan plan) {
        Salon salon = new Salon();
        salon.setId(id);
        salon.setPlan(plan);
        return salon;
    }

    private Servicio crearServicio(Long id, String nombre, Salon salon) {
        Servicio servicio = new Servicio();
        servicio.setId(id);
        servicio.setNombre(nombre);
        servicio.setSalon(salon);
        return servicio;
    }
}
