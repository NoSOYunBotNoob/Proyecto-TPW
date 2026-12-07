package eventoitch.usuarios.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import eventoitch.usuarios.dto.request.DocenteRequestDto;
import eventoitch.usuarios.dto.response.DocenteResponseDto;
import eventoitch.usuarios.service.DocenteService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/docentes")
@RequiredArgsConstructor
public class DocenteController {
    @org.springframework.beans.factory.annotation.Autowired
    private eventoitch.usuarios.security.SesionesUsuario sesionesSeguridad;
    @org.springframework.beans.factory.annotation.Autowired
    private eventoitch.usuarios.security.AccesoRecursos accesoSeguridad;

	private final DocenteService docenteService;

	@PostMapping
	public ResponseEntity<DocenteResponseDto> crearDocente(@Valid @RequestBody DocenteRequestDto dto) {
		return new ResponseEntity<>(docenteService.crearDocente(dto), HttpStatus.CREATED);
	}

	@GetMapping
	public ResponseEntity<List<DocenteResponseDto>> listarTodosDocentes() {
		return ResponseEntity.ok(docenteService.listarTodosDocentes());
	}

	@GetMapping("/{id}")
	public ResponseEntity<DocenteResponseDto> buscarDocentePorId(
			@PathVariable("id") @Positive(message = "El id no es valido") Long id) {
		return ResponseEntity.ok(docenteService.buscarDocentePorId(id));
	}

	@GetMapping("/activos")
	public ResponseEntity<List<DocenteResponseDto>> listarDocentesActivos() {
		return ResponseEntity.ok(docenteService.listarPorEstatus(true));
	}

	@PutMapping("/{id}")
	public ResponseEntity<DocenteResponseDto> modificarDocente(
			@PathVariable("id") @Positive(message = "El id no es valido") Long id,
			@Valid @RequestBody DocenteRequestDto dto) {
		return ResponseEntity.ok(docenteService.modificarDocente(id, dto));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<String> eliminarDocente(
			@PathVariable("id") @Positive(message = "El id no es valido") Long id) {
        sesionesSeguridad.suspenderUsuario(id);
		docenteService.eliminarDocente(id);
		return ResponseEntity.ok("Docente eliminado correctamente");
	}

	@GetMapping("/me")
	public ResponseEntity<DocenteResponseDto> buscarMiPerfil() {
        return ResponseEntity.ok(docenteService.buscarDocentePorId(eventoitch.usuarios.security.Identidad.usuarioId()));
    }
}
