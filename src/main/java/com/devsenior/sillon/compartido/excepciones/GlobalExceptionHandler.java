package com.devsenior.sillon.compartido.excepciones;


import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.time.Clock;

// Manejador global de excepciones
@RestControllerAdvice
public class GlobalExceptionHandler {

    // Inyección del clock mediante constructor para poder testear la fecha y hora en los tests unitarios
    private final Clock clock;

    public GlobalExceptionHandler(Clock clock) {
        this.clock = clock;
    }


    // Manejo de la excepcion RecursoNoEncontradoException
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> manejarRecursoNoEncontrado(RecursoNoEncontradoException ex)  {

        ErrorResponse respuesta = new ErrorResponse(
                404,
                "ERROR: RECURSO NO ENCONTRADO",
                ex.getMessage(),
                LocalDateTime.now(clock)
        );
        return ResponseEntity.status(404).body(respuesta);
    }

    // Manejo de la excepcion AccionNoPermitidaException
    @ExceptionHandler(AccionNoPermitidaException.class)
    public ResponseEntity<ErrorResponse> manejarAccionNoPermitida(AccionNoPermitidaException ex) {

        ErrorResponse respuesta = new ErrorResponse(
                403,
                "ERROR: ACCIÓN NO PERMITIDA",
                ex.getMessage(),
                LocalDateTime.now(clock)
        );
        return ResponseEntity.status(403).body(respuesta);
    }


    // Manejo de la excepcion CredencialesInvalidasException
    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ErrorResponse> manejarCredencialesInvalidas(CredencialesInvalidasException ex) {

        ErrorResponse respuesta = new ErrorResponse(
                403,
                "ERROR: CREDENCIALES INVÁLIDAS",
                ex.getMessage(),
                LocalDateTime.now(clock)
        );
        return ResponseEntity.status(403).body(respuesta);
    }

    // Manejo de la excepcion FirmaInvalidaException
    @ExceptionHandler(FirmaInvalidaException.class)
    public ResponseEntity<ErrorResponse> manejarFIrmaInvalida(FirmaInvalidaException ex) {

        ErrorResponse respuesta = new ErrorResponse(
                400,
                "ËRROR: FIRMA INVÁLIDA",
                ex.getMessage(),
                LocalDateTime.now(clock)
        );
        return ResponseEntity.status(400).body(respuesta);
    }

    // Manejo de la excepcion PagoRequeridoException
    @ExceptionHandler(PagoRequeridoException.class)
    public ResponseEntity<ErrorResponse> manejarPagoRequerido(PagoRequeridoException ex) {
        ErrorResponse respuesta = new ErrorResponse(
                402,
                "ERROR: PAGO REQUERIDO",
                ex.getMessage(),
                LocalDateTime.now(clock)
        );
        return ResponseEntity.status(402).body(respuesta);
    }

    // Manejo de la excepcion PasarelaException
    @ExceptionHandler(PasarelaException.class)
    public ResponseEntity<ErrorResponse> manejarPasarela(PasarelaException ex) {
        ErrorResponse respuesta = new ErrorResponse(
                402,
                "ERROR: PASARELA DE PAGO",
                ex.getMessage(),
                LocalDateTime.now(clock)
        );
        return ResponseEntity.status(502).body(respuesta);
    }

    // Manejo de la exception ReglaNegocioException
    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ErrorResponse> manejarReglaNegocio(ReglaNegocioException ex) {
        ErrorResponse respuesta = new ErrorResponse(
                409,
                "ERROR: REGLA DE NEGOCIO",
                ex.getMessage(),
                LocalDateTime.now(clock)
        );
        return ResponseEntity.status(409).body(respuesta);
    }

    // Manejo de la excepcion ServicioNoDisponibleException
    @ExceptionHandler(ServicioNoDisponibleException.class)
    public ResponseEntity<ErrorResponse> manejarServicioNoDisponible(ServicioNoDisponibleException ex) {
        ErrorResponse respuesta = new ErrorResponse(
                503,
                "ERROR: SERVICIO NO DISPONIBLE",
                ex.getMessage(),
                LocalDateTime.now(clock)
        );
        return ResponseEntity.status(503).body(respuesta);
    }

    // Manejo de excepciones propias de Spring

    // JSON MAL FORMADO
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> manejarJsonMalFormado(HttpMessageNotReadableException ex) {
        ErrorResponse respuesta = new ErrorResponse(
                400,
                "ERROR: JSON MAL FORMADO",
                ex.getMessage(),
                LocalDateTime.now(clock)
        );
        return ResponseEntity.status(400).body(respuesta);
    }

    //Parámetro obligatorio Faltante
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> manejarParametroFaltante(MissingServletRequestParameterException ex) {
        ErrorResponse respuesta = new ErrorResponse(
                400,
                "ERROR: PARAMETRO OBLIGATORIO FALTANTE",
                ex.getMessage(),
                LocalDateTime.now(clock)
        );
        return ResponseEntity.status(400).body(respuesta);
    }

    // Parametro con tipo invalido
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> manejarParametroInvalido(MethodArgumentTypeMismatchException ex) {
        ErrorResponse respuesta = new ErrorResponse(
                400,
                "ERROR: PARAMETRO CON TIPO INVALIDO",
                ex.getMessage(),
                LocalDateTime.now(clock)
        );
        return ResponseEntity.status(400).body(respuesta);
    }

    //Validacion de DTO con @Valid
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> manejarValidacionDTO(MethodArgumentNotValidException ex) {
        ErrorResponse respuesta = new ErrorResponse(
                400,
                "ERROR: VALIDACION DE DTO FALLIDA",
                ex.getBindingResult().getAllErrors().stream()
                        .map(error -> error.getDefaultMessage())
                        .reduce((msg1, msg2) -> msg1 + "; " + msg2)
                        .orElse("Error de validación desconocido"),
                LocalDateTime.now(clock)
        );
        return ResponseEntity.status(400).body(respuesta);
    }


    // Manejo de excepciones de tipo Exception (cualquier otra excepción no manejada específicamente)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> manejarExcepcionGeneral(Exception ex) {
        ErrorResponse respuesta = new ErrorResponse(
                500,
                "ERROR: EXCEPCIÓN GENERAL",
                ex.getMessage(),
                LocalDateTime.now(clock)
        );
        return ResponseEntity.status(500).body(respuesta);
    }


}
