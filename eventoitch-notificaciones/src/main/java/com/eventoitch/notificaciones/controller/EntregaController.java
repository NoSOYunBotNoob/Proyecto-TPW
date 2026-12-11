package com.eventoitch.notificaciones.controller;
import com.eventoitch.notificaciones.service.NotificacionService;
import com.eventoitch.notificaciones.dto.EntregaRequest;
import com.eventoitch.notificaciones.model.Notificacion;
import com.eventoitch.notificaciones.model.TipoNotificacion;
import com.eventoitch.notificaciones.repository.TipoNotificacionRepository;
import com.eventoitch.notificaciones.service.EntregaNotificacionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
@RestController
@RequestMapping("/api/notificaciones")
public class EntregaController {
    private final NotificacionService notificacionesAcceso;
    private final EntregaNotificacionService service;
    private final TipoNotificacionRepository tipos;
    public EntregaController(EntregaNotificacionService service, TipoNotificacionRepository tipos, NotificacionService notificacionesAcceso) {
        this.notificacionesAcceso = notificacionesAcceso;
        this.service = service;
        this.tipos = tipos;
    }
    @PostMapping("/entregas")
    public Notificacion entregar(@Valid @RequestBody EntregaRequest request) {
        return service.entregar(request); }
    @GetMapping("/tipos")
    public List<TipoNotificacion> tipos() { return notificacionesAcceso.filtrarTiposNotificacion(tipos.findAll()); }
    @PostMapping("/{id}/reintentar-correo")
    public Notificacion reintentar(@PathVariable("id") Long id) { return service.solicitarCorreo(id, null, true); }
}
