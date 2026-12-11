package eventoitch.usuarios.controller;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import eventoitch.usuarios.service.impl.FotoUsuarioService;
import lombok.RequiredArgsConstructor;

// Identidad y alcance verificados por la seguridad de usuarios.
@RestController
@RequestMapping("/api/usuarios/{id}/foto")
@RequiredArgsConstructor
public class FotoUsuarioController {
    private final FotoUsuarioService fotos;

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> guardar(@PathVariable("id") Long id, @RequestParam("foto") MultipartFile foto) {
        fotos.guardar(id, foto);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<Resource> cargar(@PathVariable("id") Long id) {
        Resource foto = fotos.cargar(id);
        return ResponseEntity.ok()
                .contentType(MediaTypeFactory.getMediaType(foto).orElse(MediaType.APPLICATION_OCTET_STREAM))
                .header("Cache-Control", "no-store")
                .header("X-Content-Type-Options", "nosniff")
                .body(foto);
    }

    @DeleteMapping
    public ResponseEntity<Void> eliminar(@PathVariable("id") Long id) {
        fotos.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
