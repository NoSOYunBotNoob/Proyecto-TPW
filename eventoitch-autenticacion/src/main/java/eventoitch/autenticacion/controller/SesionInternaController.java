package eventoitch.autenticacion.controller;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import eventoitch.autenticacion.dto.request.ValidarSesionRequestDto;
import eventoitch.autenticacion.dto.response.SesionValidadaResponseDto;
import eventoitch.autenticacion.service.AutenticacionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/autenticaciones/internal")
@RequiredArgsConstructor
public class SesionInternaController {
    private final AutenticacionService autenticacionService;

    @PostMapping("/sesiones/validar")
    public SesionValidadaResponseDto validar(@Valid @RequestBody ValidarSesionRequestDto dto) {
        return autenticacionService.validarSesion(dto.token());
    }

    @PutMapping("/usuarios/{usuarioId}/suspension")
    public ResponseEntity<Void> suspender(@PathVariable @Positive Long usuarioId) {
        autenticacionService.suspenderUsuario(usuarioId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/organizadores")
    public List<Long> organizadores() {
        return autenticacionService.listarOrganizadoresAprobados();
    }

    @GetMapping("/usuarios/{usuarioId}/estado-cuenta")
    public eventoitch.autenticacion.dto.response.EstadoCuentaInternaDto estadoCuenta(
            @PathVariable @Positive Long usuarioId) {
        return autenticacionService.estadoCuentaInterna(usuarioId);
    }
}
