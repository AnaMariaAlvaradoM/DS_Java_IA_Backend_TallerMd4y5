package com.devsenior.sillon.publico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.devsenior.sillon.chat.dto.ConocimientoSalonChat;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.publico.dto.CatalogoPublicoResponse;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;
import java.time.LocalTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class CatalogoServiceTest {

    @Mock
    private SalonRepository salonRepository;

    @Mock
    private ServicioRepository servicioRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    private CatalogoService catalogoService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        catalogoService = new CatalogoService(
                salonRepository,
                servicioRepository,
                usuarioRepository,
                new PublicoMapper()
        );
        objectMapper = new ObjectMapper();
    }

    @Test
    void obtieneCatalogoConServiciosActivosEstilistasSinCorreosYHorarioFormateado() {
        Salon salon = new Salon();
        salon.setId(1L);
        salon.setNombre("Barbería La Navaja");
        salon.setSlug("barberia-la-navaja");
        salon.setCiudad("Medellín");
        salon.setDireccion("Calle 10 # 43-20");
        salon.setTelefono("6045551234");
        salon.setConfiguracion(ConfiguracionSalon.porDefecto());

        Servicio corte = crearServicio(10L, "Corte clásico", 30, 35000, true, salon);
        Servicio inactivo = crearServicio(11L, "Servicio oculto", 45, 50000, false, salon);

        Usuario ana = new Usuario();
        ana.setId(20L);
        ana.setNombre("Ana Pérez");
        ana.setEmail("ana@salon.co");
        ana.setPassword("$2a$10$secreto");
        ana.setRol(Rol.ESTILISTA);
        ana.setActivo(true);
        ana.setSalon(salon);
        ana.setServicios(new LinkedHashSet<>(Set.of(corte, inactivo)));

        when(salonRepository.findBySlug("barberia-la-navaja")).thenReturn(Optional.of(salon));
        when(servicioRepository.findBySalonIdAndActivoTrue(1L)).thenReturn(List.of(corte));
        when(usuarioRepository.findBySalonIdAndRolAndActivoTrue(1L, Rol.ESTILISTA)).thenReturn(List.of(ana));

        CatalogoPublicoResponse respuesta = catalogoService.obtenerCatalogoPorSlug("barberia-la-navaja");

        assertEquals("Barbería La Navaja", respuesta.nombre());
        assertEquals("barberia-la-navaja", respuesta.slug());
        assertEquals("Lunes a sábado (domingos cerrado), de 8:00 a. m. a 7:00 p. m.", respuesta.horario());
        assertFalse(respuesta.horario().contains("\u00A0"));
        assertFalse(respuesta.horario().contains("\u202F"));

        assertEquals(1, respuesta.servicios().size());
        assertEquals(10L, respuesta.servicios().get(0).id());
        assertEquals("Corte clásico", respuesta.servicios().get(0).nombre());

        assertEquals(1, respuesta.estilistas().size());
        assertEquals(20L, respuesta.estilistas().get(0).id());
        assertEquals("Ana Pérez", respuesta.estilistas().get(0).nombre());
        assertEquals(List.of(10L), respuesta.estilistas().get(0).servicioIds());

        String json = objectMapper.writeValueAsString(respuesta);
        assertFalse(json.contains("@"));
        assertFalse(json.contains("ana@salon.co"));
        assertFalse(json.contains("$2a$10$secreto"));

        verify(servicioRepository).findBySalonIdAndActivoTrue(1L);
        verify(usuarioRepository).findBySalonIdAndRolAndActivoTrue(1L, Rol.ESTILISTA);
    }

    @Test
    void formateaHorarioCuandoAbreDomingos() {
        ConfiguracionSalon config = new ConfiguracionSalon(LocalTime.of(9, 0), LocalTime.of(18, 0), true, 30);

        String horario = catalogoService.formatearHorario(config);

        assertEquals("Lunes a domingo, de 9:00 a. m. a 6:00 p. m.", horario);
        assertFalse(horario.contains("\u00A0"));
        assertFalse(horario.contains("\u202F"));
    }

    @Test
    void lanza404SiSlugNoExiste() {
        when(salonRepository.findBySlug("inexistente")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> catalogoService.obtenerCatalogoPorSlug("inexistente"));
        assertThrows(RecursoNoEncontradoException.class, () -> catalogoService.obtenerConocimientoParaChat("inexistente"));
    }

    @Test
    void obtieneConocimientoParaChatConServiciosActivosOSinServicios() {
        Salon salon = new Salon();
        salon.setId(1L);
        salon.setNombre("Barbería La Navaja");
        salon.setSlug("barberia-la-navaja");
        salon.setCiudad("Medellín");
        salon.setDireccion("Calle 10 # 43-20");
        salon.setConfiguracion(ConfiguracionSalon.porDefecto());

        Servicio corte = crearServicio(10L, "Corte clásico", 45, 35000, true, salon);
        when(salonRepository.findBySlug("barberia-la-navaja")).thenReturn(Optional.of(salon));
        when(servicioRepository.findBySalonIdAndActivoTrue(1L)).thenReturn(List.of(corte));

        ConocimientoSalonChat conServicios = catalogoService.obtenerConocimientoParaChat("barberia-la-navaja");

        assertEquals(1L, conServicios.salonId());
        assertEquals("Barbería La Navaja", conServicios.salonNombre());
        assertEquals("Calle 10 # 43-20, Medellín", conServicios.direccion());
        assertEquals("- Corte clásico (45 minutos): $35000", conServicios.catalogo());

        when(servicioRepository.findBySalonIdAndActivoTrue(1L)).thenReturn(List.of());
        ConocimientoSalonChat sinServicios = catalogoService.obtenerConocimientoParaChat("barberia-la-navaja");
        assertEquals("No hay servicios disponibles actualmente.", sinServicios.catalogo());
    }

    private Servicio crearServicio(Long id, String nombre, int duracion, int precio, boolean activo, Salon salon) {
        Servicio servicio = new Servicio();
        servicio.setId(id);
        servicio.setNombre(nombre);
        servicio.setDuracionMinutos(duracion);
        servicio.setPrecio(precio);
        servicio.setActivo(activo);
        servicio.setSalon(salon);
        return servicio;
    }
}
