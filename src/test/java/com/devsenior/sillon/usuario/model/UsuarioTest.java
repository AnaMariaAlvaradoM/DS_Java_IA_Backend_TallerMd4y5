package com.devsenior.sillon.usuario.model;

import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.servicio.model.Servicio;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsuarioTest {

    @Test
    void usuarioNuevoDebeIniciarActivoYPermitirAsociarSalonYRol() {
        Salon salon = new Salon();
        salon.setNombre("Barbería La Navaja");

        Usuario usuario = new Usuario();
        usuario.setNombre("Carlos Pérez");
        usuario.setEmail("carlos@navaja.co");
        usuario.setPasswordHash("hash_seguro");
        usuario.setRol(Rol.DUENO);
        usuario.setSalon(salon);

        assertTrue(usuario.isActivo());
        assertEquals(Rol.DUENO, usuario.getRol());
        assertSame(salon, usuario.getSalon());
    }

    @Test
    void usuarioAdminPuedeNoTenerSalonAsignado() {
        Usuario admin = new Usuario();
        admin.setNombre("Admin Plataforma");
        admin.setEmail("admin@sillon.co");
        admin.setPasswordHash("hash_admin");
        admin.setRol(Rol.ADMIN);

        assertTrue(admin.isActivo());
        assertEquals(Rol.ADMIN, admin.getRol());
        assertNull(admin.getSalon());
    }

    @Test
    void ofreceServicioDebeResponderTrueSiEstaAsignadoYFalseSiNo() {
        Servicio corte = new Servicio();
        corte.setId(10L);
        corte.setNombre("Corte");

        Usuario estilista = new Usuario();
        estilista.setRol(Rol.ESTILISTA);
        estilista.setServicios(Set.of(corte));

        assertTrue(estilista.ofreceServicio(10L));
        assertFalse(estilista.ofreceServicio(99L));
        assertFalse(estilista.ofreceServicio(null));
    }
}
