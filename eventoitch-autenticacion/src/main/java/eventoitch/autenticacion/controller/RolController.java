package eventoitch.autenticacion.controller;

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

import eventoitch.autenticacion.dto.request.RolRequestDto;
import eventoitch.autenticacion.dto.response.RolResponseDto;
import eventoitch.autenticacion.service.RolService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;

@RestController
@RequestMapping("/api/roles")
@AllArgsConstructor
public class RolController {
	
	private RolService rolService;
	
	//Crear rol
	@PostMapping
	public ResponseEntity<RolResponseDto> crearRol(
			@Valid @RequestBody RolRequestDto dto){
		RolResponseDto nuevoRol = rolService.crearRol(dto);
		return new ResponseEntity<>(nuevoRol, HttpStatus.CREATED);
	}
	
	//Listar/Buscar roles
	@GetMapping
	public ResponseEntity<List<RolResponseDto>> listarTodosRoles (){
		List<RolResponseDto> roles = rolService.listarTodosRoles();
		return ResponseEntity.ok(roles);
	}
	
	@GetMapping("{id}")
	public ResponseEntity<RolResponseDto> buscarRolPorId(
			@PathVariable @Positive(message = "El id no es valido") Long id) {
		RolResponseDto rol = rolService.buscarRolPorId(id);
		return ResponseEntity.ok(rol);
	}
	
	@GetMapping("/activos")
	public ResponseEntity<List<RolResponseDto>> listarRolesActivos (){
		List<RolResponseDto> roles = rolService.listarPorActivo(true);
		return ResponseEntity.ok(roles);
	}
	
	//Modificar rol
	@PutMapping("{id}")
	public ResponseEntity<RolResponseDto> modificarRol(
			@PathVariable @Positive(message = "El id no es valido") Long id,
			@Valid @RequestBody RolRequestDto dto){
		RolResponseDto rol = rolService.modificarRol(id, dto);
		return ResponseEntity.ok(rol);
	}
	
	//Eliminar rol
	@DeleteMapping("{id}")
	public ResponseEntity<String> eliminarRol(
			@PathVariable @Positive(message = "El id no es valido") Long id){
		rolService.eliminarRol(id);
		return ResponseEntity.ok("Rol eliminado correctamente");
	}
	
}
