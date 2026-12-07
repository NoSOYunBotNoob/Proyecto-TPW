package com.eventoitch.notificaciones.controller;
import com.eventoitch.notificaciones.dto.EntregaRequest;
import com.eventoitch.notificaciones.model.*;
import com.eventoitch.notificaciones.repository.TipoNotificacionRepository;
import com.eventoitch.notificaciones.service.EntregaNotificacionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/notificaciones")
public class EntregaController {
    @org.springframework.beans.factory.annotation.Autowired
    private com.eventoitch.notificaciones.security.AccesoRecursos accesoSeguridad;
    private final EntregaNotificacionService service;
    private final TipoNotificacionRepository tipos;
    public EntregaController(EntregaNotificacionService service,TipoNotificacionRepository tipos) {
        this.service=service;this.tipos=tipos;
    }
    @PostMapping("/entregas")
    public Notificacion entregar(@Valid @RequestBody EntregaRequest request) {
        accesoSeguridad.validarCuerpo(request); return service.entregar(request); }
    @GetMapping("/tipos")
    public List<TipoNotificacion> tipos() { return accesoSeguridad.filtrar(tipos.findAll()); }
    @PostMapping("/{id}/reintentar-correo")
    public Notificacion reintentar(@PathVariable("id") Long id) { return service.solicitarCorreo(id,null,true); }
}
