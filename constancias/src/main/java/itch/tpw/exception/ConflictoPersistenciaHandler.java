package itch.tpw.exception;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestControllerAdvice
public class ConflictoPersistenciaHandler {
    @ExceptionHandler({DataIntegrityViolationException.class,OptimisticLockingFailureException.class})
    public ResponseEntity<Map<String,String>> conflicto(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("mensaje",
            "El registro cambio o ya existe. Consulte su estado antes de repetir la operacion"));
    }
}
