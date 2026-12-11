package com.eventoitchqr.exception;

import java.time.Instant;
import java.util.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);
    public record ErrorApi(Instant timestamp, int status, String mensaje, String ruta,
                           Map<String, String> errores) {}

    private ResponseEntity<ErrorApi> error(HttpStatus status, String mensaje,
                                           HttpServletRequest request, Map<String, String> errores) {
        return ResponseEntity.status(status).body(new ErrorApi(Instant.now(), status.value(),
            mensaje, request.getRequestURI(), errores));
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorApi> negocio(ApiException ex, HttpServletRequest request) {
        return error(ex.getStatus(), ex.getMessage(), request, Map.of());
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<ErrorApi> accesoDenegado(org.springframework.security.access.AccessDeniedException ex,
                                                  HttpServletRequest request) {
        return error(HttpStatus.FORBIDDEN, "No tiene permiso para realizar esta operacion", request, Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorApi> validar(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(e -> errores.put(e.getField(), e.getDefaultMessage()));
        return error(HttpStatus.BAD_REQUEST, "Datos invalidos", request, errores);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
                       ConstraintViolationException.class})
    public ResponseEntity<ErrorApi> formato(Exception ex, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST,
            "JSON o parametro invalido. Use fechaExpiracion yyyy-MM-dd'T'HH:mm:ss y el token original del QR",
            request, Map.of());
    }

    @ExceptionHandler({DataIntegrityViolationException.class, ConcurrencyFailureException.class})
    public ResponseEntity<ErrorApi> conflicto(Exception ex, HttpServletRequest request) {
        return error(HttpStatus.CONFLICT,
            "Conflicto de QR o modificacion concurrente; consulte el registro antes de reintentar",
            request, Map.of());
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorApi> baseDatos(Exception ex, HttpServletRequest request) {
        log.error("Error de base de datos en {}", request.getRequestURI(), ex);
        return error(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo acceder a la base de datos", request, Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorApi> inesperado(Exception ex, HttpServletRequest request) {
        if (ex instanceof ErrorResponse respuesta) {
            HttpStatus status = HttpStatus.resolve(respuesta.getStatusCode().value());
            return error(status == null ? HttpStatus.INTERNAL_SERVER_ERROR : status,
                respuesta.getBody().getDetail(), request, Map.of());
        }
        log.error("Error inesperado en {}", request.getRequestURI(), ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno al procesar la solicitud", request, Map.of());
    }
}
