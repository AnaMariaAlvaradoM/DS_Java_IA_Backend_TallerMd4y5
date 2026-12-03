package com.devsenior.sillon.publico.service;

import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.publico.dto.RespuestaCatalogoPublico;
import com.devsenior.sillon.salon.model.ConfiguracionSalon;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import com.devsenior.sillon.servicio.model.Servicio;
import com.devsenior.sillon.servicio.repository.ServicioRepository;
import com.devsenior.sillon.usuario.model.Rol;
import com.devsenior.sillon.usuario.model.Usuario;
import com.devsenior.sillon.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogoServiceTest {

    @Mock
    private SalonRepository salonRepository;

    @Mock
    private ServicioRepository servicioRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    private CatalogoService catalogoService;

    @BeforeEach
    void configurar() {
        catalogoService = new CatalogoService(salonRepository, servicioRepository, usuarioRepository);
    }

    @Test
    void obtenerPorSlugDebeRetornarCatalogoConServiciosYEstilistasActivos() {
        Salon salon = crearSalon(10L, "la-navaja", false, LocalTime.of(8, 0), LocalTime.of(19, 0));
        Servicio corte = crearServicio(1L, salon, "Corte", 30, 35000, true);
        Servicio barbaInactiva = crearServicio(2L, salon, "Barba", 20, 20000, false);
        Servicio tintura = crearServicio(3L, salon, "Tintura", 90, 120000, true);

        Usuario ana = crearEstilista(100L, salon, "Ana López", Set.of(tintura, corte, barbaInactiva));

        when(salonRepository.findBySlug("la-navaja")).thenReturn(Optional.of(salon));
        when(servicioRepository.findBySalonIdAndActivoTrueOrderByNombreAsc(10L))
                .thenReturn(List.of(corte, tintura));
        when(usuarioRepository.findBySalonIdAndRolAndActivoTrueOrderByNombreAsc(10L, Rol.ESTILISTA))
                .thenReturn(List.of(ana));

        RespuestaCatalogoPublico catalogo = catalogoService.obtenerPorSlug("la-navaja");

        assertEquals("La Navaja", catalogo.nombre());
        assertEquals("la-navaja", catalogo.slug());
        assertEquals("Bogotá", catalogo.ciudad());
        assertEquals("Calle 85 # 12-30", catalogo.direccion());
        assertEquals("3001234567", catalogo.telefono());
        assertEquals("Lunes a sábado (domingos cerrado), de 8:00 a. m. a 7:00 p. m.", catalogo.horario());

        assertEquals(2, catalogo.servicios().size());
        assertEquals("Corte", catalogo.servicios().get(0).nombre());
        assertEquals("Tintura", catalogo.servicios().get(1).nombre());

        assertEquals(1, catalogo.estilistas().size());
        assertEquals(100L, catalogo.estilistas().get(0).id());
        assertEquals("Ana López", catalogo.estilistas().get(0).nombre());
        assertEquals(List.of(1L, 3L), catalogo.estilistas().get(0).servicioIds());
    }

    @Test
    void obtenerPorSlugConDomingosAbiertosDebeFormatearHorarioYMediodiaCorrectamente() {
        Salon salon = crearSalon(11L, "salon-domingo", true, LocalTime.of(9, 30), LocalTime.of(12, 0));

        when(salonRepository.findBySlug("salon-domingo")).thenReturn(Optional.of(salon));
        when(servicioRepository.findBySalonIdAndActivoTrueOrderByNombreAsc(11L)).thenReturn(List.of());
        when(usuarioRepository.findBySalonIdAndRolAndActivoTrueOrderByNombreAsc(11L, Rol.ESTILISTA))
                .thenReturn(List.of());

        RespuestaCatalogoPublico catalogo = catalogoService.obtenerPorSlug("salon-domingo");

        assertEquals("Lunes a domingo, de 9:30 a. m. a 12:00 p. m.", catalogo.horario());
    }

    @Test
    void obtenerPorSlugInexistenteDebeLanzar404() {
        when(salonRepository.findBySlug("no-existe")).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> catalogoService.obtenerPorSlug("no-existe"));
        verifyNoInteractions(servicioRepository, usuarioRepository);
    }

    @Test
    void formatearCatalogoDebeListarServiciosActivosConDuracionYPrecio() {
        Salon salon = crearSalon(10L, "la-navaja", false, LocalTime.of(8, 0), LocalTime.of(19, 0));
        Servicio corte = crearServicio(1L, salon, "Corte", 30, 35000, true);
        Servicio tintura = crearServicio(3L, salon, "Tintura", 90, 120000, true);

        when(servicioRepository.findBySalonIdAndActivoTrueOrderByNombreAsc(10L))
                .thenReturn(List.of(corte, tintura));

        String textoCatalogo = catalogoService.formatearCatalogo(10L);

        assertEquals(
                "- Corte: 30 minutos, $35.000\n- Tintura: 90 minutos, $120.000",
                textoCatalogo
        );
    }

    @Test
    void formatearCatalogoSinServiciosActivosDebeRetornarMensajePorDefecto() {
        when(servicioRepository.findBySalonIdAndActivoTrueOrderByNombreAsc(10L))
                .thenReturn(List.of());

        String textoCatalogo = catalogoService.formatearCatalogo(10L);

        assertEquals("No hay servicios activos disponibles en este momento.", textoCatalogo);
    }

    @Test
    void formatearHorarioDebeFormatearConYSinDomingos() {
        ConfiguracionSalon sinDomingos = ConfiguracionSalon.porDefecto();
        ConfiguracionSalon conDomingos = ConfiguracionSalon.porDefecto();
        conDomingos.setAbreDomingo(true);
        conDomingos.setHoraApertura(LocalTime.of(9, 30));
        conDomingos.setHoraCierre(LocalTime.of(12, 0));

        assertEquals(
                "Lunes a sábado (domingos cerrado), de 8:00 a. m. a 7:00 p. m.",
                catalogoService.formatearHorario(sinDomingos)
        );
        assertEquals(
                "Lunes a domingo, de 9:30 a. m. a 12:00 p. m.",
                catalogoService.formatearHorario(conDomingos)
        );
    }

    private Salon crearSalon(Long id, String slug, boolean abreDomingo, LocalTime apertura, LocalTime cierre) {
        Salon salon = new Salon();
        salon.setId(id);
        salon.setNombre("La Navaja");
        salon.setSlug(slug);
        salon.setCiudad("Bogotá");
        salon.setDireccion("Calle 85 # 12-30");
        salon.setTelefono("3001234567");

        ConfiguracionSalon config = ConfiguracionSalon.porDefecto();
        config.setAbreDomingo(abreDomingo);
        config.setHoraApertura(apertura);
        config.setHoraCierre(cierre);
        salon.setConfiguracion(config);
        return salon;
    }

    private Servicio crearServicio(Long id, Salon salon, String nombre, int duracion, int precio, boolean activo) {
        Servicio servicio = new Servicio();
        servicio.setId(id);
        servicio.setSalon(salon);
        servicio.setNombre(nombre);
        servicio.setDescripcion("Descripción de " + nombre);
        servicio.setDuracionMinutos(duracion);
        servicio.setPrecio(precio);
        servicio.setActivo(activo);
        return servicio;
    }

    private Usuario crearEstilista(Long id, Salon salon, String nombre, Set<Servicio> servicios) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setSalon(salon);
        usuario.setNombre(nombre);
        usuario.setEmail("secreto@salon.co");
        usuario.setPasswordHash("hash-secreto");
        usuario.setRol(Rol.ESTILISTA);
        usuario.setActivo(true);
        usuario.setServicios(new LinkedHashSet<>(servicios));
        return usuario;
    }
}
