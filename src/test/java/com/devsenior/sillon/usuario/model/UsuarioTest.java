package com.devsenior.sillon.usuario.model;

import com.devsenior.sillon.salon.model.Salon;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
}
