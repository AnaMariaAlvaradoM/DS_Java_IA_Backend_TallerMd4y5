package com.devsenior.sillon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Registros que llegan al mismo tiempo, con MySQL. */
class RegistroSimultaneoTest extends PruebaDeAgenda {

    private final String clave = UUID.randomUUID().toString();
    private final String nombre = "Salón " + clave;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void borrarSalonesSimultaneos() {
        List<Long> salones = jdbc.queryForList("select id from salones where nombre = ?", Long.class, nombre);
        for (Long salonId : salones) {
            jdbc.update("delete from usuarios where salon_id = ?", salonId);
            jdbc.update("delete from salones where id = ?", salonId);
        }
    }

    @Test
    void variosSalonesConElMismoNombreRecibenSlugsDistintos() throws Exception {
        List<Integer> codigos = aLaVez(5, i -> enviar(post("/api/auth/registro"), null, registro("dueno" + i)));

        assertThat(codigos).containsOnly(201);
        assertThat(jdbc.queryForList("select slug from salones where nombre = ?", String.class, nombre))
                .containsExactlyInAnyOrder("salon-" + clave, "salon-" + clave + "-2", "salon-" + clave + "-3",
                        "salon-" + clave + "-4", "salon-" + clave + "-5");
    }

    @Test
    void elMismoCorreoALaVezSoloSeRegistraUnaVez() throws Exception {
        List<Integer> codigos = aLaVez(3, i -> enviar(post("/api/auth/registro"), null, registro("dueno")));

        assertThat(codigos).containsExactlyInAnyOrder(201, 409, 409);
    }

    private String registro(String dueno) {
        return """
                {"salonNombre":"%s","ciudad":"Medellín","direccion":"Calle 10 # 43-20","telefono":"604 555 1234",
                "nombre":"Dueño","email":"%s","password":"secreta123"}
                """.formatted(nombre, correo(dueno));
    }
}
