package com.devsenior.sillon.compartido.excepcion;

import com.devsenior.sillon.compartido.dto.ErrorRespuesta;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Manejador global de excepciones que unifica el formato de error de la API.
 */
@RestControllerAdvice
public class ManejadorExcepciones {

    private final Clock clock;

    public ManejadorExcepciones(Clock clock) {
        this.clock = clock;
    }

    @ExceptionHandler(SillonException.class)
    public ResponseEntity<ErrorRespuesta> manejarSillon(SillonException ex) {
        return construirRespuesta(ex.getEstado(), ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorRespuesta> manejarValidacion(MethodArgumentNotValidException ex) {
        String mensaje = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        if (mensaje.isEmpty()) {
            mensaje = "Datos de entrada inválidos";
        }
        return construirRespuesta(HttpStatus.BAD_REQUEST, mensaje);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorRespuesta> manejarJsonInvalido(HttpMessageNotReadableException ex) {
        return construirRespuesta(HttpStatus.BAD_REQUEST, "El cuerpo de la petición no es un JSON válido");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorRespuesta> manejarParametroFaltante(MissingServletRequestParameterException ex) {
        return construirRespuesta(HttpStatus.BAD_REQUEST, "Falta el parámetro obligatorio: " + ex.getParameterName());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorRespuesta> manejarTipoParametroInvalido(MethodArgumentTypeMismatchException ex) {
        return construirRespuesta(HttpStatus.BAD_REQUEST, "Valor inválido para el parámetro: " + ex.getName());
    }

    private ResponseEntity<ErrorRespuesta> construirRespuesta(HttpStatus estado, String mensaje) {
        ErrorRespuesta respuesta = new ErrorRespuesta(
                estado.value(),
                estado.getReasonPhrase(),
                mensaje,
                LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS)
        );
        return ResponseEntity.status(estado).body(respuesta);
    }
}
