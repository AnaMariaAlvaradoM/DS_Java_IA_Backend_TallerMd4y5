package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.devsenior.sillon.compartido.excepcion.ServicioNoDisponibleException;
import com.devsenior.sillon.ia.dto.FacturaIa;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

@ExtendWith(MockitoExtension.class)
class MotorIaServiceTest {

    @Mock
    private ProveedorIa proveedorPrincipal;

    @Mock
    private ProveedorIa proveedorRespaldo;

    private MotorIaService motorIaService;

    @BeforeEach
    void setUp() {
        lenient().when(proveedorPrincipal.nombre()).thenReturn("openai");
        lenient().when(proveedorRespaldo.nombre()).thenReturn("claude");
        motorIaService = MotorIaService.crearParaPruebas(List.of(proveedorPrincipal, proveedorRespaldo), 1024);
    }

    @Test
    void usaProveedorPrincipalCuandoRespondeExitosamente() {
        RespuestaIa esperada = new RespuestaIa(
                "{\"mensaje\":\"Hola\"}",
                new FacturaIa("openai", "gemini-2.5-flash", 100, 20, new BigDecimal("0.00008000"), 250)
        );
        when(proveedorPrincipal.estaDisponible()).thenReturn(true);
        when(proveedorPrincipal.generar("sistema", "usuario", 1024)).thenReturn(esperada);

        RespuestaIa resultado = motorIaService.generar("sistema", "usuario");

        assertNotNull(resultado);
        assertEquals("openai", resultado.factura().proveedor());
        assertEquals("{\"mensaje\":\"Hola\"}", resultado.contenido());
        verify(proveedorRespaldo, never()).generar(anyString(), anyString(), anyInt());
    }

    @Test
    void activaFallbackCuandoPrincipalFallaCon401() {
        when(proveedorPrincipal.estaDisponible()).thenReturn(true);
        when(proveedorPrincipal.generar("sistema", "usuario", 1024))
                .thenThrow(HttpClientErrorException.create(
                        HttpStatus.UNAUTHORIZED, "Unauthorized", HttpHeaders.EMPTY, null, null));

        RespuestaIa respaldo = new RespuestaIa(
                "{\"mensaje\":\"Respaldo 401\"}",
                new FacturaIa("claude", "qwen2.5:1.5b", 80, 15, BigDecimal.ZERO, 350)
        );
        when(proveedorRespaldo.estaDisponible()).thenReturn(true);
        when(proveedorRespaldo.generar("sistema", "usuario", 1024)).thenReturn(respaldo);

        RespuestaIa resultado = motorIaService.generar("sistema", "usuario");

        assertNotNull(resultado);
        assertEquals("claude", resultado.factura().proveedor());
        assertEquals("{\"mensaje\":\"Respaldo 401\"}", resultado.contenido());
        verify(proveedorRespaldo).generar("sistema", "usuario", 1024);
    }

    @Test
    void activaFallbackCuandoPrincipalFallaCon500() {
        when(proveedorPrincipal.estaDisponible()).thenReturn(true);
        when(proveedorPrincipal.generar("sistema", "usuario", 1024))
                .thenThrow(HttpServerErrorException.create(
                        HttpStatus.INTERNAL_SERVER_ERROR, "Error", HttpHeaders.EMPTY, null, null));

        RespuestaIa respaldo = new RespuestaIa(
                "{\"mensaje\":\"Respaldo\"}",
                new FacturaIa("claude", "qwen2.5:1.5b", 80, 15, BigDecimal.ZERO, 400)
        );
        when(proveedorRespaldo.estaDisponible()).thenReturn(true);
        when(proveedorRespaldo.generar("sistema", "usuario", 1024)).thenReturn(respaldo);

        RespuestaIa resultado = motorIaService.generar("sistema", "usuario");

        assertNotNull(resultado);
        assertEquals("claude", resultado.factura().proveedor());
        assertEquals("{\"mensaje\":\"Respaldo\"}", resultado.contenido());
        verify(proveedorRespaldo).generar("sistema", "usuario", 1024);
    }

    @Test
    void activaFallbackCuandoPrincipalFallaPorTimeoutDeRed() {
        when(proveedorPrincipal.estaDisponible()).thenReturn(true);
        when(proveedorPrincipal.generar("sistema", "usuario", 1024))
                .thenThrow(new ResourceAccessException("Read timed out"));

        RespuestaIa respaldo = new RespuestaIa(
                "{\"mensaje\":\"Respaldo timeout\"}",
                new FacturaIa("claude", "qwen2.5:1.5b", 80, 15, BigDecimal.ZERO, 420)
        );
        when(proveedorRespaldo.estaDisponible()).thenReturn(true);
        when(proveedorRespaldo.generar("sistema", "usuario", 1024)).thenReturn(respaldo);

        RespuestaIa resultado = motorIaService.generar("sistema", "usuario");

        assertNotNull(resultado);
        assertEquals("claude", resultado.factura().proveedor());
        assertEquals("{\"mensaje\":\"Respaldo timeout\"}", resultado.contenido());
        verify(proveedorRespaldo).generar("sistema", "usuario", 1024);
    }

    @Test
    void activaFallbackCuandoPrincipalNoEstaDisponible() {
        when(proveedorPrincipal.estaDisponible()).thenReturn(false);

        RespuestaIa respaldo = new RespuestaIa(
                "{\"mensaje\":\"Desde respaldo\"}",
                new FacturaIa("claude", "qwen2.5:1.5b", 50, 10, BigDecimal.ZERO, 300)
        );
        when(proveedorRespaldo.estaDisponible()).thenReturn(true);
        when(proveedorRespaldo.generar("sistema", "usuario", 512)).thenReturn(respaldo);

        RespuestaIa resultado = motorIaService.generar("sistema", "usuario", 512);

        assertEquals("claude", resultado.factura().proveedor());
        verify(proveedorPrincipal, never()).generar(anyString(), anyString(), anyInt());
        verify(proveedorRespaldo).generar("sistema", "usuario", 512);
    }

    @Test
    void lanza503CuandoTodosLosProveedoresFallan() {
        when(proveedorPrincipal.estaDisponible()).thenReturn(true);
        when(proveedorPrincipal.generar("sistema", "usuario", 1024))
                .thenThrow(HttpClientErrorException.create(
                        HttpStatus.UNAUTHORIZED, "Unauthorized", HttpHeaders.EMPTY, null, null));
        when(proveedorRespaldo.estaDisponible()).thenReturn(true);
        when(proveedorRespaldo.generar("sistema", "usuario", 1024))
                .thenThrow(new ResourceAccessException("Connection refused"));

        assertThrows(
                ServicioNoDisponibleException.class,
                () -> motorIaService.generar("sistema", "usuario")
        );
    }
}
