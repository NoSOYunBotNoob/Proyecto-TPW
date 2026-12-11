package com.eventoitch.exception;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.dao.*;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.*;
@RestControllerAdvice
public class ApiExceptionHandler {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ApiExceptionHandler.class);
    public record ErrorApi(Instant timestamp, int status, String mensaje, String ruta, Map<String,String> errores) {}
    private ResponseEntity<ErrorApi> error(HttpStatus status, String mensaje, HttpServletRequest req, Map<String,String> campos) {
        return ResponseEntity.status(status).body(new ErrorApi(Instant.now(), status.value(), mensaje, req.getRequestURI(), campos));
    }
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorApi> negocio(ApiException ex, HttpServletRequest req) { return error(ex.getStatus(), ex.getMessage(), req, Map.of()); }
    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<ErrorApi> accesoDenegado(
            org.springframework.security.access.AccessDeniedException ex, HttpServletRequest req) {
        return error(HttpStatus.FORBIDDEN, ex.getMessage(), req, Map.of());
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorApi> validar(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String,String> campos = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(e -> campos.put(e.getField(), e.getDefaultMessage()));
        return error(HttpStatus.BAD_REQUEST, "Datos invalidos", req, campos);
    }
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorApi> formato(Exception ex, HttpServletRequest req) { return error(HttpStatus.BAD_REQUEST, "JSON, tipo de dato o estado invalido para esta operacion", req, Map.of()); }
    @ExceptionHandler({DataIntegrityViolationException.class, ConcurrencyFailureException.class})
    public ResponseEntity<ErrorApi> conflicto(Exception ex, HttpServletRequest req) { return error(HttpStatus.CONFLICT, "Conflicto de inscripcion o modificacion concurrente; consulte el registro antes de reintentar", req, Map.of()); }
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorApi> baseDatos(Exception ex, HttpServletRequest req) { return error(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo acceder a la base de datos", req, Map.of()); }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorApi> inesperado(Exception ex, HttpServletRequest req) {
        if (ex instanceof org.springframework.web.ErrorResponse respuesta) {
            HttpStatus status = HttpStatus.resolve(respuesta.getStatusCode().value());
            return error(status == null ? HttpStatus.INTERNAL_SERVER_ERROR : status,
                respuesta.getBody().getDetail(), req, Map.of());
        }
        log.error("Error inesperado en {}", req.getRequestURI(), ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno al procesar la solicitud", req, Map.of());
    }
}
