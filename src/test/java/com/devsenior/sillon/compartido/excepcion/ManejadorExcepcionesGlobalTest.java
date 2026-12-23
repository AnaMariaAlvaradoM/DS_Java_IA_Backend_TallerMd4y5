package com.devsenior.sillon.compartido.excepcion;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ManejadorExcepcionesGlobalTest {

    private static final ZoneId ZONA_BOGOTA = ZoneId.of("America/Bogota");
    private static final Instant INSTANTE_FIJO = Instant.parse("2026-10-20T15:30:45Z");

    private ManejadorExcepcionesGlobal manejador;

    @BeforeEach
    void setUp() {
        Clock relojFijo = Clock.fixed(INSTANTE_FIJO, ZONA_BOGOTA);
        manejador = new ManejadorExcepcionesGlobal(relojFijo);
    }

    @Test
    void debeMapearTodasLasExcepcionesDeDominioConSusCodigosHttp() {
        verificarDominio(new FirmaInvalidaException("Firma inválida"), HttpStatus.BAD_REQUEST, "Firma inválida");
        verificarDominio(new CredencialesInvalidasException("Credenciales inválidas"), HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
        verificarDominio(new PagoRequeridoException("Límite alcanzado"), HttpStatus.PAYMENT_REQUIRED, "Límite alcanzado");
        verificarDominio(new AccionNoPermitidaException("Sin permiso"), HttpStatus.FORBIDDEN, "Sin permiso");
        verificarDominio(new RecursoNoEncontradoException("No encontrado"), HttpStatus.NOT_FOUND, "No encontrado");
        verificarDominio(new ReglaDeNegocioException("Conflicto de horario"), HttpStatus.CONFLICT, "Conflicto de horario");
        verificarDominio(new ErrorPasarelaException("Error en Stripe"), HttpStatus.BAD_GATEWAY, "Error en Stripe");
        verificarDominio(new ServicioNoDisponibleException("IA no disponible"), HttpStatus.SERVICE_UNAVAILABLE, "IA no disponible");
    }

    @Test
    void debeFormatearErroresDeValidacionSeparadosPorPuntoYComa() throws NoSuchMethodException {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "peticion");
        bindingResult.addError(new FieldError("peticion", "email", "debe ser un correo válido"));
        bindingResult.addError(new FieldError("peticion", "nombre", "no puede estar vacío"));

        MethodParameter parametro = new MethodParameter(
                ManejadorExcepcionesGlobalTest.class.getDeclaredMethod("metodoEjemplo", String.class), 0);
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parametro, bindingResult);

        ResponseEntity<RespuestaError> respuesta = manejador.manejarValidacion(ex);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        assertNotNull(respuesta.getBody());
        assertEquals(400, respuesta.getBody().codigo());
        assertEquals("Bad Request", respuesta.getBody().error());
        assertEquals("email: debe ser un correo válido; nombre: no puede estar vacío", respuesta.getBody().mensaje());
        assertEquals(LocalDateTime.of(2026, 10, 20, 10, 30, 45), respuesta.getBody().fecha());
    }

    @Test
    void debeManejarJsonMalFormadoParametroFaltanteTipoInvalidoYErrorInesperado() throws NoSuchMethodException {
        HttpInputMessage entradaVacia = new HttpInputMessage() {
            @Override
            public InputStream getBody() {
                return new ByteArrayInputStream(new byte[0]);
            }

            @Override
            public HttpHeaders getHeaders() {
                return HttpHeaders.EMPTY;
            }
        };
        HttpMessageNotReadableException jsonEx = new HttpMessageNotReadableException("mal formado", entradaVacia);
        ResponseEntity<RespuestaError> rJson = manejador.manejarJsonMalFormado(jsonEx);
        assertEquals(HttpStatus.BAD_REQUEST, rJson.getStatusCode());
        assertEquals(400, rJson.getBody().codigo());

        MissingServletRequestParameterException faltanteEx = new MissingServletRequestParameterException("fecha", "LocalDate");
        ResponseEntity<RespuestaError> rFaltante = manejador.manejarParametroFaltante(faltanteEx);
        assertEquals(HttpStatus.BAD_REQUEST, rFaltante.getStatusCode());
        assertEquals("Falta el parámetro obligatorio 'fecha'.", rFaltante.getBody().mensaje());

        MethodParameter parametro = new MethodParameter(
                ManejadorExcepcionesGlobalTest.class.getDeclaredMethod("metodoEjemplo", String.class), 0);
        MethodArgumentTypeMismatchException tipoEx = new MethodArgumentTypeMismatchException(
                "abc", Long.class, "id", parametro, new NumberFormatException());
        ResponseEntity<RespuestaError> rTipo = manejador.manejarTipoParametroInvalido(tipoEx);
        assertEquals(HttpStatus.BAD_REQUEST, rTipo.getStatusCode());
        assertEquals("El parámetro 'id' tiene un tipo de dato inválido.", rTipo.getBody().mensaje());

        ResponseEntity<RespuestaError> rGeneral = manejador.manejarErrorInesperado(new RuntimeException("boom"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, rGeneral.getStatusCode());
        assertEquals(500, rGeneral.getBody().codigo());
    }

    private void verificarDominio(ExcepcionDominio ex, HttpStatus estadoEsperado, String mensajeEsperado) {
        ResponseEntity<RespuestaError> respuesta = manejador.manejarExcepcionDominio(ex);

        assertEquals(estadoEsperado, respuesta.getStatusCode());
        assertNotNull(respuesta.getBody());
        assertEquals(estadoEsperado.value(), respuesta.getBody().codigo());
        assertEquals(estadoEsperado.getReasonPhrase(), respuesta.getBody().error());
        assertEquals(mensajeEsperado, respuesta.getBody().mensaje());
        assertEquals(LocalDateTime.of(2026, 10, 20, 10, 30, 45), respuesta.getBody().fecha());
    }

    @SuppressWarnings("unused")
    private void metodoEjemplo(String valor) {
    }
}
