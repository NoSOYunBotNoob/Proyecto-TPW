package itch.tpw.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@FeignClient(name="eventoitch-autenticacion",contextId="permisosOrganizador",url="${AUTENTICACION_URL:http://localhost:7072}")
public interface PermisosUsuarioClient {
 @GetMapping("/api/autenticaciones/internal/usuarios/{id}/roles")Permisos obtener(@PathVariable("id")Long id);
 @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown=true)
 record Permisos(Long usuarioId,List<String> roles){}
}


