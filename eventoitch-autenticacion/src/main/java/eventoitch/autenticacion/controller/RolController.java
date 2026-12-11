package eventoitch.autenticacion.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import eventoitch.autenticacion.dto.request.RolDescripcionRequestDto;
import eventoitch.autenticacion.dto.response.RolResponseDto;
import eventoitch.autenticacion.service.RolService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
public class RolController {
    private final RolService rolService;

    @PutMapping("/{id}/descripcion")
    public ResponseEntity<RolResponseDto> modificarDescripcion(
            @PathVariable @Positive Long id, @Valid @RequestBody RolDescripcionRequestDto dto) {
        return ResponseEntity.ok(rolService.modificarDescripcion(id, dto));
    }
}
