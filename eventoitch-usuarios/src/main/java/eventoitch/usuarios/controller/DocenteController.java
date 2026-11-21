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

import eventoitch.usuarios.dto.request.DocenteRequestDto;
import eventoitch.usuarios.dto.response.DocenteResponseDto;
import eventoitch.usuarios.service.DocenteService;
import lombok.AllArgsConstructor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/docentes")
@AllArgsConstructor
public class DocenteController {
	
	private DocenteService docenteService;
	
	//Crear docente
	@PostMapping
	public ResponseEntity<DocenteRequestDto> crearDocente(
			@Valid @RequestBody DocenteRequestDto dto){
		DocenteRequestDto nuevoDocente = docenteService.crearDocente(dto);
		return new ResponseEntity<>(nuevoDocente, HttpStatus.CREATED);
	}
	
	//Listar/Buscar docentes
	@GetMapping
	public ResponseEntity<List<DocenteResponseDto>> listarTodosDocentes (){
		List<DocenteResponseDto> docentes = docenteService.listarTodosDocentes();
		return ResponseEntity.ok(docentes);
	}
	
	@GetMapping("{id}")
	public ResponseEntity<DocenteResponseDto> buscarDocentePorId(
			@PathVariable @Positive(message = "El id no es valido") Long id) {
		DocenteResponseDto docente = docenteService.buscarDocentePorId(id);
		return ResponseEntity.ok(docente);
	}

	@GetMapping("/me")
	public ResponseEntity<DocenteResponseDto> buscarMiPerfil(
			@AuthenticationPrincipal Jwt jwt) {
		Number usuarioId = jwt.getClaim("usuarioId");
		return ResponseEntity.ok(
				docenteService.buscarDocentePorId(usuarioId.longValue()));
	}
	
	@GetMapping("/activos")
	public ResponseEntity<List<DocenteResponseDto>> listarDocentesActivos (){
		List<DocenteResponseDto> docentes = docenteService.listarPorEstatus(true);
		return ResponseEntity.ok(docentes);
	}
	
	//Modificar docente
	@PutMapping("{id}")
	public ResponseEntity<DocenteRequestDto> modificarDocente(
			@PathVariable @Positive(message = "El id no es valido") Long id,
			@Valid @RequestBody DocenteRequestDto dto){
		DocenteRequestDto docente = docenteService.modificarDocente(id, dto);
		return ResponseEntity.ok(docente);
	}
	
	//Eliminar docente
	@DeleteMapping("{id}")
	public ResponseEntity<String> eliminarDocente(
			@PathVariable @Positive(message = "El id no es valido") Long id){
		docenteService.eliminarDocente(id);
		return ResponseEntity.ok("Docente eliminado correctamente");
	}
	
}
