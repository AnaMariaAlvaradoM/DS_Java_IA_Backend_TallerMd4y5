package com.devsenior.sillon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.transaction.support.TransactionTemplate;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.ia.IaPropiedades;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.CreditoServicio;
import com.devsenior.sillon.salon.SalonRepository;

/** Los créditos de IA contra MySQL, también con peticiones simultáneas. */
class CreditosTest extends PruebaDeAgenda {

    @Autowired
    private CreditoServicio creditoServicio;
    @Autowired
    private SalonRepository salonRepository;
    @Autowired
    private TransactionTemplate transaccion;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private IaPropiedades iaPropiedades;

    private Long salonId;

    @BeforeEach
    void buscarSalon() throws Exception {
        salonId = leer(pedir("/api/salon", camilo), 200).get("id").asLong();
    }

    @Test
    void consumirRestaUnoYSinCreditosResponde402() {
        creditoServicio.verificar(salonId);
        assertThat(creditoServicio.consumir(salonId)).isEqualTo(9);

        dejarEn(0);

        assertThatThrownBy(() -> creditoServicio.verificar(salonId)).isInstanceOf(PagoRequeridoException.class);
        assertThatThrownBy(() -> creditoServicio.consumir(salonId)).isInstanceOf(PagoRequeridoException.class);
        assertThat(creditos()).isZero();
        assertThatThrownBy(() -> creditoServicio.verificar(-1L)).isInstanceOf(NoEncontradoException.class);
    }

    @Test
    void conUnSoloCreditoYVariasPeticionesALaVezSoloUnaLoConsume() throws Exception {
        dejarEn(1);

        List<Integer> codigos = aLaVez(6, i -> {
            MockHttpServletResponse resultado = new MockHttpServletResponse();
            try {
                creditoServicio.consumir(salonId);
            } catch (PagoRequeridoException ex) {
                resultado.setStatus(402);
            }
            return resultado;
        });

        assertThat(codigos).containsExactlyInAnyOrder(200, 402, 402, 402, 402, 402);
        assertThat(creditos()).isZero();
    }

    @Test
    void configurarElHorarioNoDevuelveUnCreditoConsumidoAlMismoTiempo() {
        transaccion.executeWithoutResult(estado -> {
            var salon = salonRepository.findById(salonId).orElseThrow();
            CompletableFuture.runAsync(() -> creditoServicio.consumir(salonId)).join();
            salon.setConfiguracion(new ConfiguracionSalon(LocalTime.of(9, 0), LocalTime.of(18, 0), true, 30));
        });

        assertThat(creditos()).isEqualTo(9);
        assertThat(salonRepository.findById(salonId).orElseThrow().getConfiguracion().getHoraApertura())
                .isEqualTo(LocalTime.of(9, 0));
    }

    @Test
    void laConfiguracionDeLaIaSeLeeYNoMuestraLlaves() {
        assertThat(iaPropiedades.openai().modelo()).isNotBlank();
        assertThat(iaPropiedades.claude().url()).startsWith("https://");
        assertThat(iaPropiedades.tiempoRespuesta()).hasSeconds(20);
        assertThat(iaPropiedades.toString()).doesNotContain("llave");
    }

    private void dejarEn(int creditos) {
        jdbc.update("update salones set creditos_ia = ? where id = ?", creditos, salonId);
    }

    private int creditos() {
        return jdbc.queryForObject("select creditos_ia from salones where id = ?", Integer.class, salonId);
    }
}
