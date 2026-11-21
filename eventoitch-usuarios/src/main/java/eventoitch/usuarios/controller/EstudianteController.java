package eventoitch.usuarios.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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
import lombok.AllArgsConstructor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/estudiantes")
@AllArgsConstructor
public class EstudianteController {
	
	private EstudianteService estudianteService;
	
	//Crear estudiante
	@PostMapping
	public ResponseEntity<EstudianteRequestDto> crearEstudiante(
			@Valid @RequestBody EstudianteRequestDto dto){
		EstudianteRequestDto nuevoEstudiante = estudianteService.crearEstudiante(dto);
		return new ResponseEntity<>(nuevoEstudiante, HttpStatus.CREATED);
	}
	
	//Listar/Buscar estudiantes
	@GetMapping
	public ResponseEntity<List<EstudianteResponseDto>> listarTodosEstudiantes (){
		List<EstudianteResponseDto> estudiantes = estudianteService.listarTodosEstudiantes();
		return ResponseEntity.ok(estudiantes);
	}
	
	@GetMapping("{id}")
	public ResponseEntity<EstudianteResponseDto> buscarEstudiantePorId(
			@PathVariable @Positive(message = "El id no es valido") Long id) {
		EstudianteResponseDto estudiante = estudianteService.buscarEstudiantePorId(id);
		return ResponseEntity.ok(estudiante);
	}

	@GetMapping("/me")
	public ResponseEntity<EstudianteResponseDto> buscarMiPerfil(
			@AuthenticationPrincipal Jwt jwt) {
		Number usuarioId = jwt.getClaim("usuarioId");
		return ResponseEntity.ok(
				estudianteService.buscarEstudiantePorId(usuarioId.longValue()));
	}
	
	@GetMapping("/activos")
	public ResponseEntity<List<EstudianteResponseDto>> listarEstudiantesActivos (){
		List<EstudianteResponseDto> estudiantes = estudianteService.listarPorEstatus(true);
		return ResponseEntity.ok(estudiantes);
	}
	
	//Modificar estudiante
	@PutMapping("{id}")
	public ResponseEntity<EstudianteRequestDto> modificarEstudiante(
			@PathVariable @Positive(message = "El id no es valido") Long id,
			@Valid @RequestBody EstudianteRequestDto dto){
		EstudianteRequestDto estudiante = estudianteService.modificarEstudiante(id, dto);
		return ResponseEntity.ok(estudiante);
	}
	
	//Eliminar estudiante
	@DeleteMapping("{id}")
	public ResponseEntity<String> eliminarEstudiante(
			@PathVariable @Positive(message = "El id no es valido") Long id){
		estudianteService.eliminarEstudiante(id);
		return ResponseEntity.ok("Estudiante eliminado correctamente");
	}
	
}
