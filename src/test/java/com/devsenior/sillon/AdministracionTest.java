package com.devsenior.sillon;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import tools.jackson.databind.JsonNode;

/** Un ADMIN se registra como una cuenta normal y su rol se cambia en la base de datos. */
class AdministracionTest extends PruebaDeAgenda {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void soloElAdminVeTodosLosSalonesYNoEntraALasRutasDelDueno() throws Exception {
        String admin = registrar("Equipo Sillón", "admin");
        assertThat(pedir("/api/admin/salones", admin).getStatus()).isEqualTo(403);
        jdbc.update("update usuarios set rol = 'ADMIN' where email = ?", correo("admin"));
        long navaja = leer(pedir("/api/salon", camilo), 200).get("id").asLong();

        JsonNode salones = leer(pedir("/api/admin/salones", admin), 200);

        assertThat(salones.valueStream().map(salon -> salon.get("id").asLong()).toList()).contains(navaja);
        assertThat(salones.get(0).size()).isEqualTo(10);
        assertThat(pedir("/api/admin/salones", camilo).getStatus()).isEqualTo(403);
        assertThat(pedir("/api/admin/salones", null).getStatus()).isEqualTo(401);
        for (String ruta : new String[] {"/api/salon", "/api/servicios", "/api/estilistas", "/api/clientes",
                "/api/citas", "/api/solicitudes"}) {
            assertThat(pedir(ruta, admin).getStatus()).as(ruta).isEqualTo(403);
        }
    }
}
