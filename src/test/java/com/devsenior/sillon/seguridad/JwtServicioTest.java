package com.devsenior.sillon.seguridad;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;

class JwtServicioTest {

    private static final String SECRETO = "texto-de-prueba-con-mas-de-32-caracteres";
    private static final Clock RELOJ =
            Clock.fixed(Instant.parse("2026-10-20T15:00:00Z"), ZoneId.of("America/Bogota"));

    private final JwtServicio jwtServicio = new JwtServicio(SECRETO, 120, RELOJ);
    private final String token = jwtServicio.crear(camilo());

    @Test
    void unTokenValidoDevuelveElCorreo() {
        assertThat(jwtServicio.leerEmail(token)).contains("camilo@navaja.co");
    }

    @Test
    void elTokenSirveAntesDeLos120MinutosYVenceDespues() {
        assertThat(conMinutosDespues(119).leerEmail(token)).contains("camilo@navaja.co");
        assertThat(conMinutosDespues(121).leerEmail(token)).isEmpty();
    }

    @Test
    void unTokenAlteradoNoSirve() {
        String[] partes = token.split("\\.");
        char primera = partes[2].charAt(0);
        String firmaAlterada = (primera == 'A' ? 'B' : 'A') + partes[2].substring(1);

        assertThat(jwtServicio.leerEmail(partes[0] + "." + partes[1] + "." + firmaAlterada)).isEmpty();
    }

    @Test
    void unTokenFirmadoConOtroSecretoNoSirve() {
        JwtServicio otro = new JwtServicio("otro-secreto-de-prueba-con-mas-de-32-letras", 120, RELOJ);

        assertThat(jwtServicio.leerEmail(otro.crear(camilo()))).isEmpty();
    }

    @Test
    void unTextoCualquieraNoSirve() {
        assertThat(jwtServicio.leerEmail("no-es-un-token")).isEmpty();
        assertThat(jwtServicio.leerEmail("")).isEmpty();
    }

    private JwtServicio conMinutosDespues(long minutos) {
        return new JwtServicio(SECRETO, 120, Clock.offset(RELOJ, Duration.ofMinutes(minutos)));
    }

    private static Usuario camilo() {
        Salon salon = new Salon("Barbería La Navaja", "barberia-la-navaja", "Medellín", "Calle 10 # 43-20",
                "6045551234", 10, LocalDateTime.of(2026, 10, 20, 10, 0));
        return new Usuario("Camilo Ríos", "camilo@navaja.co", "cifrada", Rol.DUENO, salon);
    }
}
