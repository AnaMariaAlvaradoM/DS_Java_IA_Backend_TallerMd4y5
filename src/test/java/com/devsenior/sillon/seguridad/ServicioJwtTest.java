package com.devsenior.sillon.seguridad;

import com.devsenior.sillon.usuario.model.Rol;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServicioJwtTest {

    private static final String SECRETO_PRUEBA = "clave-secreta-de-prueba-con-al-menos-32-bytes";

    @Test
    void debeGenerarYExtraerCorreoRolYSalonId() {
        ServicioJwt servicioJwt = new ServicioJwt(SECRETO_PRUEBA, 60);
        UsuarioPrincipal principal = new UsuarioPrincipal(
                10L,
                25L,
                "dueno@salon.co",
                "hash",
                Rol.DUENO,
                true
        );

        String token = servicioJwt.generarToken(principal);

        assertTrue(servicioJwt.esTokenValido(token));
        assertEquals("dueno@salon.co", servicioJwt.extraerCorreo(token));
        assertEquals(Rol.DUENO, servicioJwt.extraerRol(token));
        assertEquals(25L, servicioJwt.extraerSalonId(token));
    }

    @Test
    void adminSinSalonDebeGenerarTokenConSalonIdNulo() {
        ServicioJwt servicioJwt = new ServicioJwt(SECRETO_PRUEBA, 60);
        UsuarioPrincipal admin = new UsuarioPrincipal(
                1L,
                null,
                "admin@sillon.co",
                "hash",
                Rol.ADMIN,
                true
        );

        String token = servicioJwt.generarToken(admin);

        assertTrue(servicioJwt.esTokenValido(token));
        assertEquals("admin@sillon.co", servicioJwt.extraerCorreo(token));
        assertEquals(Rol.ADMIN, servicioJwt.extraerRol(token));
        assertNull(servicioJwt.extraerSalonId(token));
    }

    @Test
    void debeRechazarTokenInvalidoOMalformado() {
        ServicioJwt servicioJwt = new ServicioJwt(SECRETO_PRUEBA, 60);

        assertFalse(servicioJwt.esTokenValido(null));
        assertFalse(servicioJwt.esTokenValido(" "));
        assertFalse(servicioJwt.esTokenValido("token.invalido.cualquiera"));
    }

    @Test
    void debeRechazarTokenFirmadoConOtroSecreto() {
        ServicioJwt emisor = new ServicioJwt(SECRETO_PRUEBA, 60);
        ServicioJwt verificador = new ServicioJwt("otro-secreto-completamente-diferente-32-bytes", 60);
        UsuarioPrincipal principal = new UsuarioPrincipal(2L, 5L, "a@b.co", "hash", Rol.ESTILISTA, true);

        String token = emisor.generarToken(principal);

        assertFalse(verificador.esTokenValido(token));
    }

    @Test
    void debeRechazarTokenExpirado() {
        ServicioJwt servicioJwtExpirado = new ServicioJwt(SECRETO_PRUEBA, -1);
        UsuarioPrincipal principal = new UsuarioPrincipal(3L, 8L, "exp@sillon.co", "hash", Rol.DUENO, true);

        String token = servicioJwtExpirado.generarToken(principal);

        assertFalse(servicioJwtExpirado.esTokenValido(token));
    }
}
