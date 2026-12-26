package com.devsenior.sillon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

import jakarta.persistence.EntityManager;

/** Necesita MySQL encendido. Cada prueba se deshace al terminar: no deja datos en la base. */
@SpringBootTest
@Transactional
class PersistenciaBaseTest {

    private final String sufijo = UUID.randomUUID().toString();

    @Autowired
    private SalonRepository salonRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void guardaElSalonConSuPlanYHorarioInicialYSuDueno() {
        Salon salon = salonRepository.save(nuevoSalon());
        Usuario dueno = usuarioRepository.saveAndFlush(nuevoUsuario(salon));
        entityManager.clear();

        Salon guardado = salonRepository.findBySlug(salon.getSlug()).orElseThrow();
        assertThat(guardado.getPlan()).isEqualTo(Plan.GRATIS);
        assertThat(guardado.getCreditosIa()).isEqualTo(10);
        assertThat(guardado.getFechaCreacion()).isEqualTo(LocalDateTime.of(2026, 10, 20, 10, 30));
        assertThat(guardado.getConfiguracion().getHoraApertura()).isEqualTo(LocalTime.of(8, 0));
        assertThat(guardado.getConfiguracion().getHoraCierre()).isEqualTo(LocalTime.of(19, 0));
        assertThat(guardado.getConfiguracion().isAbreDomingos()).isFalse();
        assertThat(guardado.getConfiguracion().getIntervaloMinutos()).isEqualTo(30);

        Usuario usuario = usuarioRepository.findById(dueno.getId()).orElseThrow();
        assertThat(usuario.getRol()).isEqualTo(Rol.DUENO);
        assertThat(usuario.isActivo()).isTrue();
        assertThat(usuario.getSalon().getId()).isEqualTo(guardado.getId());
    }

    @Test
    void noPermiteDosUsuariosConElMismoCorreo() {
        Salon salon = salonRepository.save(nuevoSalon());
        usuarioRepository.saveAndFlush(nuevoUsuario(salon));

        assertThatThrownBy(() -> usuarioRepository.saveAndFlush(nuevoUsuario(salon)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private Salon nuevoSalon() {
        return new Salon("Barbería La Navaja", "prueba-" + sufijo, "Medellín", "Calle 10 # 43-20", "6045551234", 10,
                LocalDateTime.of(2026, 10, 20, 10, 30));
    }

    private Usuario nuevoUsuario(Salon salon) {
        return new Usuario("Camilo Ríos", "camilo." + sufijo + "@navaja.co", "cifrada", Rol.DUENO, salon);
    }
}
