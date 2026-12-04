package com.devsenior.sillon.compartido.excepcion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.devsenior.sillon.compartido.dto.ErrorRespuesta;
import java.lang.reflect.Method;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

class ManejadorExcepcionesTest {

    private static final LocalDateTime FECHA_ESPERADA = LocalDateTime.of(2026, 12, 1, 10, 0, 0);

    private ManejadorExcepciones manejador;

    @BeforeEach
    void setUp() {
        Clock relojFijo = Clock.fixed(Instant.parse("2026-12-01T15:00:00Z"), ZoneId.of("America/Bogota"));
        manejador = new ManejadorExcepciones(relojFijo);
    }

    @Test
    void manejaTodasLasExcepcionesPropiasConFormatoUnico() {
        verificarExcepcionPropia(new SolicitudInvalidaException("Firma inválida"), HttpStatus.BAD_REQUEST);
        verificarExcepcionPropia(new CredencialesInvalidasException("Credenciales incorrectas"), HttpStatus.UNAUTHORIZED);
        verificarExcepcionPropia(new PagoRequeridoException("Sin créditos"), HttpStatus.PAYMENT_REQUIRED);
        verificarExcepcionPropia(new AccesoDenegadoException("Acción prohibida"), HttpStatus.FORBIDDEN);
        verificarExcepcionPropia(new RecursoNoEncontradoException("Salón no encontrado"), HttpStatus.NOT_FOUND);
        verificarExcepcionPropia(new ConflictoException("Horario cruzado"), HttpStatus.CONFLICT);
        verificarExcepcionPropia(new PasarelaException("Error en Stripe"), HttpStatus.BAD_GATEWAY);
        verificarExcepcionPropia(new ServicioNoDisponibleException("IA no disponible"), HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void manejaErroresDeValidacionConcatenadosPorPuntoYComa() throws NoSuchMethodException {
        BeanPropertyBindingResult resultado = new BeanPropertyBindingResult(new Object(), "registro");
        resultado.addError(new FieldError("registro", "email", "debe ser un correo válido"));
        resultado.addError(new FieldError("registro", "password", "debe tener entre 8 y 72 caracteres"));

        Method metodo = ManejadorExcepcionesTest.class.getDeclaredMethod("metodoAuxiliar", String.class);
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(new MethodParameter(metodo, 0), resultado);

        ResponseEntity<ErrorRespuesta> respuesta = manejador.manejarValidacion(ex);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertNotNull(respuesta.getBody());
        assertEquals(400, respuesta.getBody().codigo());
        assertEquals("Bad Request", respuesta.getBody().error());
        assertEquals(
                "email: debe ser un correo válido; password: debe tener entre 8 y 72 caracteres",
                respuesta.getBody().mensaje()
        );
        assertEquals(FECHA_ESPERADA, respuesta.getBody().fecha());
    }

    @Test
    void manejaJsonInvalido() {
        HttpMessageNotReadableException ex = mock(HttpMessageNotReadableException.class);

        ResponseEntity<ErrorRespuesta> respuesta = manejador.manejarJsonInvalido(ex);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertNotNull(respuesta.getBody());
        assertEquals(400, respuesta.getBody().codigo());
        assertEquals(FECHA_ESPERADA, respuesta.getBody().fecha());
    }

    @Test
    void manejaParametroFaltante() {
        MissingServletRequestParameterException ex = new MissingServletRequestParameterException("fecha", "LocalDate");

        ResponseEntity<ErrorRespuesta> respuesta = manejador.manejarParametroFaltante(ex);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertNotNull(respuesta.getBody());
        assertEquals("Falta el parámetro obligatorio: fecha", respuesta.getBody().mensaje());
        assertEquals(FECHA_ESPERADA, respuesta.getBody().fecha());
    }

    @Test
    void manejaTipoDeParametroInvalido() {
        MethodArgumentTypeMismatchException ex = mock(MethodArgumentTypeMismatchException.class);
        when(ex.getName()).thenReturn("fecha");

        ResponseEntity<ErrorRespuesta> respuesta = manejador.manejarTipoParametroInvalido(ex);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertNotNull(respuesta.getBody());
        assertEquals("Valor inválido para el parámetro: fecha", respuesta.getBody().mensaje());
        assertEquals(FECHA_ESPERADA, respuesta.getBody().fecha());
    }

    private void verificarExcepcionPropia(SillonException ex, HttpStatus estadoEsperado) {
        ResponseEntity<ErrorRespuesta> respuesta = manejador.manejarSillon(ex);
        assertEquals(estadoEsperado, respuesta.getStatusCode());
        assertNotNull(respuesta.getBody());
        assertEquals(estadoEsperado.value(), respuesta.getBody().codigo());
        assertEquals(estadoEsperado.getReasonPhrase(), respuesta.getBody().error());
        assertEquals(ex.getMessage(), respuesta.getBody().mensaje());
        assertEquals(FECHA_ESPERADA, respuesta.getBody().fecha());
    }

    @SuppressWarnings("unused")
    private void metodoAuxiliar(String valor) {
    }
}
