package com.devsenior.sillon.salon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;

class SalonServicioTest {

    private SalonRepository salonRepository;
    private SalonServicio salonServicio;
    private GeneradorSlug generadorSlug;
    private Salon salon;

    @BeforeEach
    void setUp() {
        salonRepository = mock(SalonRepository.class);
        salonServicio = new SalonServicio(salonRepository, new SalonMapper());
        generadorSlug = new GeneradorSlug(salonRepository);

        salon = new Salon();
        salon.setId(1L);
        salon.setNombre("Barbería La Navaja");
        salon.setSlug("barberia-la-navaja");
        salon.setCiudad("Medellín");
        salon.setDireccion("Calle 10 # 43-20");
        salon.setTelefono("604 555 1234");
        salon.setPlan(Plan.GRATIS);
        salon.setCreditosIa(10);
        salon.setConfiguracion(ConfiguracionSalon.porDefecto());
        salon.setFechaCreacion(LocalDateTime.of(2026, 10, 20, 8, 0));
    }

    @ParameterizedTest
    @CsvSource({
            "'Barbería La Navaja', barberia-la-navaja",
            "'  Salón   Aurora & Spa! ', salon-aurora-spa",
            "'Diseño y Peinados Ñandú', diseno-y-peinados-nandu",
            "'!!!', salon"
    })
    @DisplayName("NormalizadorSlug elimina tildes, caracteres especiales y espacios extremos")
    void normalizadorSlug_casosDeNegocio(String entrada, String esperado) {
        assertEquals(esperado, NormalizadorSlug.normalizar(entrada));
    }

    @Test
    @DisplayName("GeneradorSlug agrega sufijo incremental -2 y -3 cuando el slug ya existe")
    void generadorSlug_colisionesIncrementanSufijo() {
        when(salonRepository.existsBySlug("barberia-la-navaja")).thenReturn(true);
        when(salonRepository.existsBySlug("barberia-la-navaja-2")).thenReturn(true);
        when(salonRepository.existsBySlug("barberia-la-navaja-3")).thenReturn(false);

        String generado = generadorSlug.generar("Barbería La Navaja");

        assertEquals("barberia-la-navaja-3", generado);
    }

    @Test
    @DisplayName("Obtener mi salón devuelve los datos y configuración del salón autenticado")
    void obtener_salonExistente_devuelveDto() {
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        SalonRespuesta respuesta = salonServicio.obtener(1L);

        assertEquals(1L, respuesta.id());
        assertEquals("barberia-la-navaja", respuesta.slug());
        assertEquals(Plan.GRATIS, respuesta.plan());
        assertEquals(10, respuesta.creditosIa());
        assertFalse(respuesta.configuracion().abreDomingos());
    }

    @Test
    @DisplayName("Obtener salón inexistente lanza RecursoNoEncontradoException (404)")
    void obtener_salonInexistente_lanza404() {
        when(salonRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> salonServicio.obtener(99L));
    }

    @Test
    @DisplayName("Actualizar configuración válida modifica horario, domingos e intervalo")
    void actualizarConfiguracion_horarioValido_actualizaDatos() {
        when(salonRepository.findById(1L)).thenReturn(Optional.of(salon));

        ConfiguracionPeticion peticion = new ConfiguracionPeticion(
                LocalTime.of(9, 0),
                LocalTime.of(20, 0),
                true,
                45
        );

        SalonRespuesta respuesta = salonServicio.actualizarConfiguracion(1L, peticion);

        assertEquals(LocalTime.of(9, 0), respuesta.configuracion().horaApertura());
        assertEquals(LocalTime.of(20, 0), respuesta.configuracion().horaCierre());
        assertTrue(respuesta.configuracion().abreDomingos());
        assertEquals(45, respuesta.configuracion().intervaloMinutos());
    }

    @ParameterizedTest
    @CsvSource({
            "19:00, 08:00",
            "10:00, 10:00"
    })
    @DisplayName("Actualizar configuración con hora de apertura posterior o igual a cierre lanza 409")
    void actualizarConfiguracion_aperturaNoAnteriorACierre_lanza409(String apertura, String cierre) {
        ConfiguracionPeticion peticion = new ConfiguracionPeticion(
                LocalTime.parse(apertura),
                LocalTime.parse(cierre),
                false,
                30
        );

        assertThrows(ReglaNegocioException.class,
                () -> salonServicio.actualizarConfiguracion(1L, peticion));
    }

    @Test
    @DisplayName("Listar todos los salones devuelve la lista ordenada para administración")
    void listarTodos_devuelveSalonesOrdenados() {
        when(salonRepository.findAll(org.mockito.ArgumentMatchers.any(org.springframework.data.domain.Sort.class)))
                .thenReturn(java.util.List.of(salon));

        var lista = salonServicio.listarTodos();

        assertEquals(1, lista.size());
        assertEquals("Barbería La Navaja", lista.get(0).nombre());
    }
}
