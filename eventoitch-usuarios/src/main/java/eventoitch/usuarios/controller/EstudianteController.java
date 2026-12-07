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

import eventoitch.usuarios.dto.request.EstudianteRequestDto;
import eventoitch.usuarios.dto.response.EstudianteResponseDto;
import eventoitch.usuarios.service.EstudianteService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/estudiantes")
@RequiredArgsConstructor
public class EstudianteController {
    @org.springframework.beans.factory.annotation.Autowired
    private eventoitch.usuarios.security.SesionesUsuario sesionesSeguridad;
    @org.springframework.beans.factory.annotation.Autowired
    private eventoitch.usuarios.security.AccesoRecursos accesoSeguridad;

	private final EstudianteService estudianteService;

	@PostMapping
	public ResponseEntity<EstudianteResponseDto> crearEstudiante(@Valid @RequestBody EstudianteRequestDto dto) {
		return new ResponseEntity<>(estudianteService.crearEstudiante(dto), HttpStatus.CREATED);
	}

	@GetMapping
	public ResponseEntity<List<EstudianteResponseDto>> listarTodosEstudiantes() {
		return ResponseEntity.ok(estudianteService.listarTodosEstudiantes());
	}

	@GetMapping("/{id}")
	public ResponseEntity<EstudianteResponseDto> buscarEstudiantePorId(
			@PathVariable("id") @Positive(message = "El id no es valido") Long id) {
		return ResponseEntity.ok(estudianteService.buscarEstudiantePorId(id));
	}

	@GetMapping("/activos")
	public ResponseEntity<List<EstudianteResponseDto>> listarEstudiantesActivos() {
		return ResponseEntity.ok(estudianteService.listarPorEstatus(true));
	}

	@PutMapping("/{id}")
	public ResponseEntity<EstudianteResponseDto> modificarEstudiante(
			@PathVariable("id") @Positive(message = "El id no es valido") Long id,
			@Valid @RequestBody EstudianteRequestDto dto) {
		return ResponseEntity.ok(estudianteService.modificarEstudiante(id, dto));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<String> eliminarEstudiante(
			@PathVariable("id") @Positive(message = "El id no es valido") Long id) {
        sesionesSeguridad.suspenderUsuario(id);
		estudianteService.eliminarEstudiante(id);
		return ResponseEntity.ok("Estudiante eliminado correctamente");
	}

	@GetMapping("/me")
	public ResponseEntity<EstudianteResponseDto> buscarMiPerfil() {
        return ResponseEntity.ok(estudianteService.buscarEstudiantePorId(eventoitch.usuarios.security.Identidad.usuarioId()));
    }
}
