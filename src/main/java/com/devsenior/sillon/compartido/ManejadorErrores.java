package com.devsenior.sillon.compartido;

import java.time.Clock;
import java.time.DateTimeException;
import java.util.stream.Collectors;

import org.hibernate.exception.DataException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Convierte las excepciones en el formato único de error. */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

    private final Clock reloj;

    public ManejadorErrores(Clock reloj) {
        this.reloj = reloj;
    }

    @ExceptionHandler(NoEncontradoException.class)
    public ResponseEntity<ErrorRespuesta> noEncontrado(NoEncontradoException ex) {
        return responder(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ErrorRespuesta> reglaNegocio(ReglaNegocioException ex) {
        return responder(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(PagoRequeridoException.class)
    public ResponseEntity<ErrorRespuesta> pagoRequerido(PagoRequeridoException ex) {
        return responder(HttpStatus.PAYMENT_REQUIRED, ex.getMessage());
    }

    @ExceptionHandler(AccionNoPermitidaException.class)
    public ResponseEntity<ErrorRespuesta> accionNoPermitida(AccionNoPermitidaException ex) {
        return responder(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ErrorRespuesta> credencialesInvalidas(CredencialesInvalidasException ex) {
        return responder(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    @ExceptionHandler(FirmaInvalidaException.class)
    public ResponseEntity<ErrorRespuesta> firmaInvalida(FirmaInvalidaException ex) {
        return responder(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(PasarelaException.class)
    public ResponseEntity<ErrorRespuesta> pasarela(PasarelaException ex) {
        return responder(HttpStatus.BAD_GATEWAY, ex.getMessage());
    }

    @ExceptionHandler(IaNoDisponibleException.class)
    public ResponseEntity<ErrorRespuesta> iaNoDisponible(IaNoDisponibleException ex) {
        return responder(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorRespuesta> datosInvalidos(MethodArgumentNotValidException ex) {
        String mensaje = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return responder(HttpStatus.BAD_REQUEST, mensaje.isEmpty() ? "Los datos enviados no son válidos" : mensaje);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorRespuesta> jsonMalFormado(HttpMessageNotReadableException ex) {
        return responder(HttpStatus.BAD_REQUEST, "El cuerpo de la petición falta o no es un JSON válido");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorRespuesta> parametroFaltante(MissingServletRequestParameterException ex) {
        return responder(HttpStatus.BAD_REQUEST, "Falta el parámetro " + ex.getParameterName());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorRespuesta> parametroInvalido(MethodArgumentTypeMismatchException ex) {
        return responder(HttpStatus.BAD_REQUEST, "El valor de " + ex.getName() + " no es válido");
    }

    /** Una fecha tan lejana que no se puede calcular, como el año 999999999. */
    @ExceptionHandler(DateTimeException.class)
    public ResponseEntity<ErrorRespuesta> fechaFueraDeRango(DateTimeException ex) {
        return responder(HttpStatus.BAD_REQUEST, "La fecha está fuera del rango permitido");
    }

    /** Dos peticiones simultáneas pueden pasar la revisión de duplicados: la base de datos rechaza la segunda. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorRespuesta> datoRepetido(DataIntegrityViolationException ex) {
        log.warn("La base de datos rechazó un registro", ex);
        // No está repetido: la base no admite el valor. PostgreSQL rechaza, por ejemplo, el carácter nulo
        if (ex.getCause() instanceof DataException) {
            return responder(HttpStatus.BAD_REQUEST, "Uno de los datos tiene un valor o un carácter no permitido");
        }
        return responder(HttpStatus.CONFLICT, "El dato ya existe o choca con otro registro");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorRespuesta> inesperado(Exception ex) {
        // Spring ya asigna un código a errores como una ruta inexistente (404) o un método no permitido (405)
        if (ex instanceof ErrorResponse respuesta) {
            HttpStatus estado = HttpStatus.resolve(respuesta.getStatusCode().value());
            if (estado != null && estado.is4xxClientError()) {
                return responder(estado, estado == HttpStatus.NOT_FOUND
                        ? "La ruta no existe"
                        : "La petición no es válida para esta ruta");
            }
        }
        log.error("Error inesperado", ex);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error inesperado. Intente de nuevo");
    }

    /** Siempre JSON, aunque la petición pida otro formato: si no, el error saldría sin cuerpo. */
    private ResponseEntity<ErrorRespuesta> responder(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).contentType(MediaType.APPLICATION_JSON).body(ErrorRespuesta.de(estado, mensaje, reloj));
    }
}
