package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devsenior.sillon.compartido.ServicioIaNoDisponibleException;

@ExtendWith(MockitoExtension.class)
class AsistenteIaTest {

    @Mock
    private ProveedorIa proveedorPrincipal;

    @Mock
    private ProveedorIa proveedorRespaldo;

    private AsistenteIa asistente;

    @BeforeEach
    void setUp() {
        asistente = new AsistenteIa(proveedorPrincipal, proveedorRespaldo);
    }

    @Test
    void usaElProveedorPrincipalSinTocarElRespaldo() {
        RespuestaProveedor esperada = respuesta("respuesta principal", "gemini");
        when(proveedorPrincipal.responder(anyList())).thenReturn(esperada);

        RespuestaProveedor respuesta = asistente.responder(List.of(MensajeIa.usuario("Hola")));

        assertEquals(esperada, respuesta);
        verify(proveedorRespaldo, never()).responder(anyList());
    }

    @Test
    void caeAlProveedorDeRespaldoSiElPrincipalFalla() {
        RespuestaProveedor esperada = respuesta("respuesta de respaldo", "claude");
        when(proveedorPrincipal.responder(anyList()))
                .thenThrow(new ServicioIaNoDisponibleException("principal caído"));
        when(proveedorRespaldo.responder(anyList())).thenReturn(esperada);

        RespuestaProveedor respuesta = asistente.responder(List.of(MensajeIa.usuario("Hola")));

        assertEquals(esperada, respuesta);
        verify(proveedorRespaldo).responder(anyList());
    }

    @Test
    void responde503SiLosDosProveedoresFallan() {
        when(proveedorPrincipal.responder(anyList()))
                .thenThrow(new ServicioIaNoDisponibleException("principal caído"));
        when(proveedorRespaldo.responder(anyList()))
                .thenThrow(new ServicioIaNoDisponibleException("respaldo caído"));

        ServicioIaNoDisponibleException ex = assertThrows(ServicioIaNoDisponibleException.class,
                () -> asistente.responder(List.of(MensajeIa.usuario("Hola"))));

        assertEquals(503, ex.getCodigo());
    }

    private RespuestaProveedor respuesta(String contenido, String proveedor) {
        return new RespuestaProveedor(contenido, new FacturaIa(
                proveedor, "modelo", 10, 5, new BigDecimal("0.000001"), 10));
    }
}
