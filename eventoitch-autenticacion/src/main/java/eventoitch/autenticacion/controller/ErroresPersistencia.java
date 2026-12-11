package eventoitch.autenticacion.controller;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Distingue fallos de persistencia de credenciales o sesiones invalidas. */
@RestControllerAdvice(basePackages = "eventoitch.autenticacion.controller")
public class ErroresPersistencia {
    public record ErrorPersistencia(String mensaje) {}

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    public ResponseEntity<ErrorPersistencia> indisponibilidad() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorPersistencia("No fue posible consultar o guardar los datos de Autenticacion"));
    }
}
