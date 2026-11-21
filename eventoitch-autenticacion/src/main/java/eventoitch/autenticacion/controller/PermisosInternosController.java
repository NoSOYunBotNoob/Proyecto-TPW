package eventoitch.autenticacion.controller;
import org.springframework.web.bind.annotation.*;
import eventoitch.autenticacion.service.AutenticacionService;
import java.util.List;
@RestController
public class PermisosInternosController {
 private final AutenticacionService service;
 public PermisosInternosController(AutenticacionService service){this.service=service;}
 @GetMapping("/api/autenticaciones/internal/usuarios/{id}/roles")
 public Permisos permisos(@PathVariable("id")Long id){
  var cuenta=service.buscarMiAutenticacion(id);return new Permisos(cuenta.getUsuarioId(),cuenta.getRoles());
 }
 public record Permisos(Long usuarioId,List<String> roles){}
}
