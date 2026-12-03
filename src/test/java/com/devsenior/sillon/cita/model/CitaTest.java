package com.devsenior.sillon.cita.model;

import com.devsenior.sillon.cliente.model.Cliente;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.servicio.model.Servicio;
import com.devsenior.sillon.usuario.model.Rol;
import com.devsenior.sillon.usuario.model.Usuario;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class CitaTest {

    @Test
    void citaDebeAsociarSusCuatroRelacionesYCongelarPrecioDelServicio() {
        Salon salon = new Salon();
        salon.setNombre("Salón Central");

        Servicio servicio = new Servicio();
        servicio.setNombre("Corte clásico");
        servicio.setDuracionMinutos(30);
        servicio.setPrecio(25000);

        Usuario estilista = new Usuario();
        estilista.setNombre("Ana Gómez");
        estilista.setRol(Rol.ESTILISTA);

        Cliente cliente = new Cliente();
        cliente.setNombre("Laura Ruiz");
        cliente.setTelefono("+573001112233");

        LocalDateTime inicio = LocalDateTime.of(2026, 12, 10, 10, 0);
        LocalDateTime fin = inicio.plusMinutes(servicio.getDuracionMinutos());

        Cita cita = new Cita();
        cita.setSalon(salon);
        cita.setServicio(servicio);
        cita.setEstilista(estilista);
        cita.setCliente(cliente);
        cita.setInicio(inicio);
        cita.setFin(fin);
        cita.setEstado(EstadoCita.CONFIRMADA);
        cita.setOrigen(OrigenCita.SALON);
        cita.setPrecio(servicio.getPrecio());
        cita.setNota("Cliente puntual");

        // Cambiar el precio futuro del servicio no debe afectar el precio congelado de la cita
        servicio.setPrecio(35000);

        assertSame(salon, cita.getSalon());
        assertSame(servicio, cita.getServicio());
        assertSame(estilista, cita.getEstilista());
        assertSame(cliente, cita.getCliente());
        assertEquals(inicio, cita.getInicio());
        assertEquals(fin, cita.getFin());
        assertEquals(EstadoCita.CONFIRMADA, cita.getEstado());
        assertEquals(OrigenCita.SALON, cita.getOrigen());
        assertEquals(25000, cita.getPrecio());
        assertEquals("Cliente puntual", cita.getNota());
    }
}
