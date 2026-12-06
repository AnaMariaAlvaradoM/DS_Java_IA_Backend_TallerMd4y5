package com.devsenior.sillon;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import com.devsenior.sillon.cita.Cita;
import com.devsenior.sillon.cita.EstadoCita;
import com.devsenior.sillon.cita.OrigenCita;
import com.devsenior.sillon.cliente.Cliente;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.NegocioProperties;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;

/**
 * Datos del anexo del enunciado (Barbería La Navaja) para los tests. El reloj está fijo el lunes 19 de octubre
 * de 2026 a las 9:00 a. m. en Bogotá: los tests dan el mismo resultado sin importar el día en que se corran.
 */
public final class DatosDePrueba {

    public static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    public static final LocalDateTime AHORA = LocalDateTime.of(2026, 10, 19, 9, 0);
    public static final Clock RELOJ = Clock.fixed(AHORA.atZone(BOGOTA).toInstant(), BOGOTA);
    public static final NegocioProperties NEGOCIO = new NegocioProperties(10, 300, 200, 2);

    public static final Long SALON_ID = 1L;
    public static final Long CORTE_ID = 10L;
    public static final Long BARBA_ID = 11L;
    public static final Long MATEO_ID = 20L;
    public static final Long SARA_ID = 21L;
    public static final Long DUENO_ID = 2L;

    private DatosDePrueba() {
    }

    public static Salon salon(Plan plan, int creditos) {
        Salon salon = new Salon();
        salon.setId(SALON_ID);
        salon.setNombre("Barbería La Navaja");
        salon.setSlug("barberia-la-navaja");
        salon.setCiudad("Medellín");
        salon.setDireccion("Calle 10 # 43-20");
        salon.setTelefono("604 555 1234");
        salon.setPlan(plan);
        salon.setCreditosIa(creditos);
        salon.setConfiguracion(ConfiguracionSalon.porDefecto());
        salon.setFechaCreacion(AHORA.minusDays(30));
        return salon;
    }

    public static Servicio corte(Salon salon) {
        return servicio(CORTE_ID, "Corte clásico", 45, 35000, salon);
    }

    public static Servicio barba(Salon salon) {
        return servicio(BARBA_ID, "Arreglo de barba", 30, 20000, salon);
    }

    public static Servicio servicio(Long id, String nombre, int minutos, int precio, Salon salon) {
        Servicio servicio = new Servicio();
        servicio.setId(id);
        servicio.setNombre(nombre);
        servicio.setDuracionMinutos(minutos);
        servicio.setPrecio(precio);
        servicio.setActivo(true);
        servicio.setSalon(salon);
        return servicio;
    }

    public static Usuario estilista(Long id, String nombre, Salon salon, Servicio... servicios) {
        Usuario estilista = new Usuario();
        estilista.setId(id);
        estilista.setNombre(nombre);
        estilista.setEmail(nombre.toLowerCase().replace(' ', '.') + "@navaja.co");
        estilista.setPassword("hash");
        estilista.setRol(Rol.ESTILISTA);
        estilista.setActivo(true);
        estilista.setSalon(salon);
        for (Servicio servicio : servicios) {
            estilista.getServicios().add(servicio);
        }
        return estilista;
    }

    public static Cliente cliente(Salon salon) {
        Cliente cliente = new Cliente();
        cliente.setId(30L);
        cliente.setNombre("Andrés Gómez");
        cliente.setTelefono("3102223344");
        cliente.setSalon(salon);
        return cliente;
    }

    public static Cita cita(Long id, Salon salon, Usuario estilista, Servicio servicio, LocalDateTime inicio,
                            EstadoCita estado) {
        Cita cita = new Cita();
        cita.setId(id);
        cita.setSalon(salon);
        cita.setEstilista(estilista);
        cita.setServicio(servicio);
        cita.setCliente(cliente(salon));
        cita.setInicio(inicio);
        cita.setFin(inicio.plusMinutes(servicio.getDuracionMinutos()));
        cita.setPrecio(servicio.getPrecio());
        cita.setEstado(estado);
        cita.setOrigen(OrigenCita.SALON);
        cita.setFechaCreacion(AHORA.minusHours(1));
        cita.setFechaActualizacion(AHORA.minusHours(1));
        return cita;
    }

    public static UsuarioPrincipal dueno() {
        return new UsuarioPrincipal(DUENO_ID, SALON_ID, "camilo@navaja.co", "hash", Rol.DUENO, true);
    }

    public static UsuarioPrincipal principalEstilista(Long id) {
        return new UsuarioPrincipal(id, SALON_ID, "estilista" + id + "@navaja.co", "hash", Rol.ESTILISTA, true);
    }
}
