package com.devsenior.sillon.servicio.mapper;

import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.servicio.dto.RespuestaServicio;
import com.devsenior.sillon.servicio.dto.SolicitudServicio;
import com.devsenior.sillon.servicio.model.Servicio;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServicioMapperTest {

    private final ServicioMapper mapper = new ServicioMapper();

    @Test
    void aEntidadDebeUsarActivoTruePorDefectoYLimpiarEspacios() {
        Salon salon = new Salon();
        salon.setId(10L);
        SolicitudServicio solicitud = new SolicitudServicio(
                "  Corte clásico  ",
                "  Incluye lavado  ",
                30,
                25000,
                null
        );

        Servicio servicio = mapper.aEntidad(solicitud, salon);

        assertSame(salon, servicio.getSalon());
        assertEquals("Corte clásico", servicio.getNombre());
        assertEquals("Incluye lavado", servicio.getDescripcion());
        assertEquals(30, servicio.getDuracionMinutos());
        assertEquals(25000, servicio.getPrecio());
        assertTrue(servicio.isActivo());
    }

    @Test
    void actualizarEntidadDebeRespetarActivoFalseYDescripcionNula() {
        Servicio servicio = new Servicio();
        servicio.setId(5L);
        servicio.setActivo(true);
        SolicitudServicio solicitud = new SolicitudServicio(
                "Barba",
                null,
                20,
                18000,
                false
        );

        mapper.actualizarEntidad(servicio, solicitud);

        assertEquals("Barba", servicio.getNombre());
        assertNull(servicio.getDescripcion());
        assertEquals(20, servicio.getDuracionMinutos());
        assertEquals(18000, servicio.getPrecio());
        assertFalse(servicio.isActivo());
    }

    @Test
    void aRespuestaDebeMapearTodosLosCampos() {
        Servicio servicio = new Servicio();
        servicio.setId(7L);
        servicio.setNombre("Tinte");
        servicio.setDescripcion("Color completo");
        servicio.setDuracionMinutos(90);
        servicio.setPrecio(120000);
        servicio.setActivo(true);

        RespuestaServicio respuesta = mapper.aRespuesta(servicio);

        assertEquals(7L, respuesta.id());
        assertEquals("Tinte", respuesta.nombre());
        assertEquals("Color completo", respuesta.descripcion());
        assertEquals(90, respuesta.duracionMinutos());
        assertEquals(120000, respuesta.precio());
        assertTrue(respuesta.activo());
    }
}
