package com.devsenior.sillon.ia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devsenior.sillon.compartido.IaNoDisponibleException;

@ExtendWith(MockitoExtension.class)
class AsistenteIaTest {

    private static final SolicitudIa SOLICITUD =
            new SolicitudIa("Instrucciones", List.of(new MensajeIa(RolMensaje.CLIENTE, "Hola")));
    private static final RespuestaIa RESPUESTA =
            new RespuestaIa("Hola", new Factura("prueba", "modelo", 1, 1, BigDecimal.ZERO, 1));

    @Mock
    private ProveedorIa principal;

    @Mock
    private ProveedorIa respaldo;

    private AsistenteIa asistente;

    @BeforeEach
    void preparar() {
        asistente = new AsistenteIa(List.of(principal, respaldo));
    }

    @Test
    void siElPrincipalRespondeNoSeUsaElRespaldo() {
        when(principal.generar(SOLICITUD)).thenReturn(RESPUESTA);

        assertThat(asistente.responder(SOLICITUD)).isEqualTo(RESPUESTA);
        verifyNoInteractions(respaldo);
    }

    @Test
    void siElPrincipalFallaRespondeElRespaldo() {
        when(principal.generar(SOLICITUD)).thenThrow(new ProveedorIaException("falla"));
        when(respaldo.generar(SOLICITUD)).thenReturn(RESPUESTA);

        assertThat(asistente.responder(SOLICITUD)).isEqualTo(RESPUESTA);
    }

    @Test
    void siNingunoRespondeLaIaNoEstaDisponible() {
        when(principal.generar(SOLICITUD)).thenThrow(new ProveedorIaException("falla"));
        when(respaldo.generar(SOLICITUD)).thenThrow(new ProveedorIaException("falta la llave"));

        assertThatThrownBy(() -> asistente.responder(SOLICITUD)).isInstanceOf(IaNoDisponibleException.class);
        verify(respaldo).generar(SOLICITUD);
    }
}
