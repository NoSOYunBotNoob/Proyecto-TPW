
package com.eventoitch.notificaciones.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.eventoitch.notificaciones.dto.NotificacionRequest;
import com.eventoitch.notificaciones.dto.EnviarCorreoRequest;
import com.eventoitch.notificaciones.model.Notificacion;
import com.eventoitch.notificaciones.service.NotificacionService;
import com.eventoitch.notificaciones.service.CorreoService;

import jakarta.validation.Valid;

// Identidad y alcance verificados por seguridad de usuarios.
@RestController
@RequestMapping("/api/notificaciones")
public class NotificacionController {
    @org.springframework.beans.factory.annotation.Autowired
    private com.eventoitch.notificaciones.security.AccesoRecursos accesoSeguridad;

    private final NotificacionService notificacionService;
    private final com.eventoitch.notificaciones.service.EntregaNotificacionService entregas;

    public NotificacionController(
            NotificacionService notificacionService,
            com.eventoitch.notificaciones.service.EntregaNotificacionService entregas) {

        this.notificacionService = notificacionService;
        this.entregas = entregas;
    }

    @PostMapping
    public ResponseEntity<?> crear(
            @Valid @RequestBody NotificacionRequest request) {
        accesoSeguridad.validarCuerpo(request);

        try {
            Notificacion resultado = notificacionService.crear(request);

            return ResponseEntity.status(HttpStatus.CREATED).body(resultado);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping
    public ResponseEntity<List<Notificacion>> obtenerTodas() {
        return ResponseEntity.ok(accesoSeguridad.filtrar(notificacionService.obtenerTodas()));
    }

    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<List<Notificacion>> obtenerPorUsuario(
            @PathVariable Long usuarioId) { return ResponseEntity.ok(accesoSeguridad.filtrar(
                notificacionService.obtenerPorUsuario(usuarioId)));
    }

    @GetMapping("/no-leidas")
    public ResponseEntity<List<Notificacion>> obtenerNoLeidas() {
        return ResponseEntity.ok(accesoSeguridad.filtrar(notificacionService.obtenerNoLeidas()));
    }

    @GetMapping("/usuario/{usuarioId}/no-leidas")
    public ResponseEntity<List<Notificacion>> obtenerNoLeidasPorUsuario(
            @PathVariable Long usuarioId) { return ResponseEntity.ok(accesoSeguridad.filtrar(
                notificacionService.obtenerNoLeidasPorUsuario(usuarioId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable Long id) {

        try {
            return ResponseEntity.ok(notificacionService.buscarPorId(id));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}/leer")
    public ResponseEntity<?> marcarComoLeida(@PathVariable Long id) {

        try {
            return ResponseEntity.ok(
                    notificacionService.marcarComoLeida(id));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/enviar-correo")
    public ResponseEntity<?> enviarCorreo(
            @PathVariable Long id,
            @Valid @RequestBody EnviarCorreoRequest request) {
        accesoSeguridad.validarCuerpo(request);

        try {
            var notificacion=entregas.solicitarCorreo(id,request.getCorreoDestinatario(),false);
            return ResponseEntity.accepted().body(notificacion);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));

        } catch (org.springframework.web.server.ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error",
                            "No fue posible enviar el correo: " + e.getMessage()));
        }
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {

        try {
            notificacionService.eliminar(id);

            return ResponseEntity.ok(
                    Map.of("mensaje", "Notificación eliminada correctamente"));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }
}




