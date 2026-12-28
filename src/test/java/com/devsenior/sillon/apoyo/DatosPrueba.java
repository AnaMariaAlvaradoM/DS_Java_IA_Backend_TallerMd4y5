package com.devsenior.sillon.apoyo;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.test.util.ReflectionTestUtils;

import com.devsenior.sillon.cita.Cita;
import com.devsenior.sillon.cita.EstadoCita;
import com.devsenior.sillon.cita.OrigenCita;
import com.devsenior.sillon.cliente.Cliente;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;

/** Datos y reloj fijo para los tests: siempre dan el mismo resultado sin importar el día. */
public final class DatosPrueba {

    private DatosPrueba() {
    }

    /** Lunes 14 de diciembre de 2026, 10:00 a. m. en Bogotá. */
    public static Clock reloj() {
        return Clock.fixed(Instant.parse("2026-12-14T15:00:00Z"), ZoneId.of("America/Bogota"));
    }

    public static Salon salon(long id) {
        Salon s = new Salon();
        ReflectionTestUtils.setField(s, "id", id);
        s.setNombre("Barbería La Navaja");
        s.setSlug("barberia-la-navaja");
        s.setCiudad("Medellín");
        s.setDireccion("Calle 10 # 43-20");
        s.setTelefono("604 555 1234");
        s.setPlan(Plan.GRATIS);
        s.setCreditosIa(10);
        return s;
    }

    public static Servicio servicio(long id, Salon salon, String nombre, int minutos, long precio) {
        Servicio s = new Servicio();
        ReflectionTestUtils.setField(s, "id", id);
        s.setNombre(nombre);
        s.setDuracionMinutos(minutos);
        s.setPrecio(precio);
        s.setActivo(true);
        s.setSalon(salon);
        return s;
    }

    public static Usuario estilista(long id, Salon salon, Servicio... servicios) {
        Usuario u = new Usuario();
        ReflectionTestUtils.setField(u, "id", id);
        u.setNombre("Sara Mejía");
        u.setEmail("sara@navaja.co");
        u.setPassword("hash");
        u.setRol(Rol.ESTILISTA);
        u.setActivo(true);
        u.setSalon(salon);
        for (Servicio s : servicios) {
            u.getServicios().add(s);
        }
        return u;
    }

    public static Cliente cliente(long id, Salon salon) {
        Cliente c = new Cliente();
        ReflectionTestUtils.setField(c, "id", id);
        c.setNombre("Andrés Gómez");
        c.setTelefono("3102223344");
        c.setSalon(salon);
        return c;
    }

    public static Cita cita(Salon salon, Servicio servicio, Usuario estilista, Cliente cliente, EstadoCita estado,
                            LocalDateTime inicio) {
        Cita c = new Cita();
        c.setSalon(salon);
        c.setServicio(servicio);
        c.setEstilista(estilista);
        c.setCliente(cliente);
        c.setEstado(estado);
        c.setOrigen(OrigenCita.SALON);
        c.setInicio(inicio);
        c.setFin(inicio.plusMinutes(servicio.getDuracionMinutos()));
        c.setPrecio(servicio.getPrecio());
        return c;
    }
}
