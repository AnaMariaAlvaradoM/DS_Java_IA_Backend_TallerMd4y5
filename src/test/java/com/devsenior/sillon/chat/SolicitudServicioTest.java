package com.devsenior.sillon.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.AdditionalAnswers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.ia.RolMensaje;
import com.devsenior.sillon.salon.SalonRepository;

@ExtendWith(MockitoExtension.class)
class SolicitudServicioTest {

    private static final Long SALON_ID = 1L;
    /** En UTC ya es el día siguiente; en Colombia son las 8:00 p. m. */
    private static final Clock RELOJ =
            Clock.fixed(Instant.parse("2026-10-21T01:00:00Z"), ZoneId.of("America/Bogota"));

    @Mock
    private SolicitudContactoRepository solicitudContactoRepository;

    @Mock
    private SalonRepository salonRepository;

    private SolicitudServicio solicitudServicio;

    @BeforeEach
    void preparar() {
        solicitudServicio = new SolicitudServicio(solicitudContactoRepository, salonRepository, RELOJ);
    }

    @Test
    void guardaSoloLosMensajesDelClienteConLaHoraDeColombia() {
        SolicitudContacto solicitud = crear(new ChatPeticion(" Juliana ", " 315 444 5566 ", List.of(
                new ChatPeticion.Turno(RolMensaje.CLIENTE, "¿Cuánto cuesta el corte?"),
                new ChatPeticion.Turno(RolMensaje.ASISTENTE, "Cuesta $35.000"),
                new ChatPeticion.Turno(RolMensaje.CLIENTE, "Quiero reservar"))));

        assertThat(solicitud.getMensajes()).isEqualTo("¿Cuánto cuesta el corte?\nQuiero reservar");
        assertThat(solicitud.getClienteNombre()).isEqualTo("Juliana");
        assertThat(solicitud.getClienteContacto()).isEqualTo("315 444 5566");
        assertThat(solicitud.getMotivo()).isEqualTo(MotivoSolicitud.PEDIDO_POR_IA);
        assertThat(solicitud.getEstado()).isEqualTo(EstadoSolicitud.PENDIENTE);
        assertThat(solicitud.getFechaCreacion()).isEqualTo(LocalDateTime.of(2026, 10, 20, 20, 0));
    }

    @Test
    void siLosMensajesNoCabenConservaLosUltimos2000Caracteres() {
        List<ChatPeticion.Turno> turnos = Stream.concat(
                Stream.generate(() -> new ChatPeticion.Turno(RolMensaje.CLIENTE, "a".repeat(500))).limit(19),
                Stream.of(new ChatPeticion.Turno(RolMensaje.CLIENTE, "Quiero reservar"))).toList();

        assertThat(crear(new ChatPeticion("Juliana", "3154445566", turnos)).getMensajes())
                .hasSize(2000)
                .endsWith("\nQuiero reservar");
    }

    @Test
    void unaSolicitudSeAtiendeUnaSolaVez() {
        when(solicitudContactoRepository.findByIdAndSalonId(5L, SALON_ID)).thenReturn(Optional.of(
                new SolicitudContacto(null, "Juliana", "3154445566", "Hola", MotivoSolicitud.PEDIDO_POR_IA,
                        LocalDateTime.now(RELOJ))));

        assertThat(solicitudServicio.atender(SALON_ID, 5L).estado()).isEqualTo(EstadoSolicitud.ATENDIDA);
        assertThatThrownBy(() -> solicitudServicio.atender(SALON_ID, 5L)).isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void unaSolicitudDeOtroSalonNoSeEncuentra() {
        when(solicitudContactoRepository.findByIdAndSalonId(5L, SALON_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> solicitudServicio.atender(SALON_ID, 5L)).isInstanceOf(NoEncontradoException.class);
    }

    private SolicitudContacto crear(ChatPeticion peticion) {
        when(solicitudContactoRepository.save(any())).then(AdditionalAnswers.returnsFirstArg());
        solicitudServicio.crear(SALON_ID, peticion, MotivoSolicitud.PEDIDO_POR_IA);
        ArgumentCaptor<SolicitudContacto> guardada = ArgumentCaptor.forClass(SolicitudContacto.class);
        verify(solicitudContactoRepository).save(guardada.capture());
        return guardada.getValue();
    }
}
