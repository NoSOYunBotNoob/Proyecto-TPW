package eventoitch.usuarios.client;

import java.time.Instant;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "eventoitch-autenticacion", contextId = "sesionesAutenticacion")
public interface AutenticacionApi {
    record Solicitud(String token) {
        @Override
        public String toString() {
            return "Solicitud[token=oculto]";
        }
    }
    record Sesion(String jti, Long usuarioId, String username, boolean aprobada,
            boolean organizadorAprobado, List<String> roles, Instant expiraEn) {}

    @PostMapping("/api/autenticaciones/internal/sesiones/validar")
    Sesion validar(@RequestBody Solicitud solicitud);

    @PutMapping("/api/autenticaciones/internal/usuarios/{usuarioId}/suspension")
    void suspender(@PathVariable("usuarioId") Long usuarioId);

    @GetMapping("/api/autenticaciones/internal/organizadores")
    List<Long> organizadores();
}
