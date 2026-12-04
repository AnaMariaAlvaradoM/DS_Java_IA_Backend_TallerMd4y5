package com.devsenior.sillon.publico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.devsenior.sillon.cita.CitaService;
import com.devsenior.sillon.cita.EstadoCita;
import com.devsenior.sillon.cita.OrigenCita;
import com.devsenior.sillon.cita.dto.CitaRequest;
import com.devsenior.sillon.cita.dto.CitaResponse;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReservaPublicaServiceTest {

    @Mock
    private SalonRepository salonRepository;

    @Mock
    private CitaService citaService;

    private ReservaPublicaService reservaPublicaService;

    @BeforeEach
    void setUp() {
        reservaPublicaService = new ReservaPublicaService(salonRepository, citaService);
    }

    @Test
    void resuelveSalonPorSlugYDelegaEnCitaServiceComoPendienteEnLinea() {
        Salon salon = new Salon();
        salon.setId(7L);
        salon.setSlug("barberia-la-navaja");

        LocalDateTime inicio = LocalDateTime.of(2026, 12, 2, 11, 0);
        CitaRequest request = new CitaRequest("Mateo", "3001234567", 10L, 20L, inicio, "Reserva web");
        CitaResponse esperada = new CitaResponse(
                100L,
                inicio,
                inicio.plusMinutes(30),
                EstadoCita.PENDIENTE,
                OrigenCita.EN_LINEA,
                35000,
                10L,
                "Corte",
                20L,
                "Carlos",
                "Mateo",
                "3001234567",
                "Reserva web",
                LocalDateTime.of(2026, 12, 1, 13, 0),
                LocalDateTime.of(2026, 12, 1, 13, 0)
        );

        when(salonRepository.findBySlug("barberia-la-navaja")).thenReturn(Optional.of(salon));
        when(citaService.agendarInterno(7L, request, EstadoCita.PENDIENTE, OrigenCita.EN_LINEA))
                .thenReturn(esperada);

        CitaResponse respuesta = reservaPublicaService.reservarEnLinea("barberia-la-navaja", request);

        assertSame(esperada, respuesta);
        assertEquals(EstadoCita.PENDIENTE, respuesta.estado());
        assertEquals(OrigenCita.EN_LINEA, respuesta.origen());
        verify(citaService).agendarInterno(7L, request, EstadoCita.PENDIENTE, OrigenCita.EN_LINEA);
    }

    @Test
    void lanza404SiSlugNoExiste() {
        CitaRequest request = new CitaRequest(
                "Mateo",
                "3001234567",
                10L,
                20L,
                LocalDateTime.of(2026, 12, 2, 11, 0),
                null
        );
        when(salonRepository.findBySlug("inexistente")).thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                () -> reservaPublicaService.reservarEnLinea("inexistente", request)
        );
        verify(citaService, never()).agendarInterno(any(), any(), any(), any());
    }
}
