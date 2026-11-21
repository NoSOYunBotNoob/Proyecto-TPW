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

import eventoitch.usuarios.dto.request.UsuarioRequestDto;
import eventoitch.usuarios.dto.response.UsuarioResponseDto;
import eventoitch.usuarios.service.UsuarioService;
import lombok.AllArgsConstructor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/usuarios")
@AllArgsConstructor
public class UsuarioController {
	
	private UsuarioService usuarioService;
	
	//Crear usuario
	@PostMapping
	public ResponseEntity<UsuarioRequestDto> crearUsuario(
			@Valid @RequestBody UsuarioRequestDto dto){
		UsuarioRequestDto nuevoUsuario = usuarioService.crearUsuario(dto);
		return new ResponseEntity<>(nuevoUsuario, HttpStatus.CREATED);
	}
	
	//Listar/Buscar usuarios
	@GetMapping
	public ResponseEntity<List<UsuarioResponseDto>> listarTodosUsuarios (){
		List<UsuarioResponseDto> usuarios = usuarioService.listarTodosUsuarios();
		return ResponseEntity.ok(usuarios);
	}
	
	@GetMapping("{id}")
	public ResponseEntity<UsuarioResponseDto> buscarUsuarioPorId(
			@PathVariable @Positive(message = "El id no es valido") Long id) {
		UsuarioResponseDto usuario = usuarioService.buscarUsuarioPorId(id);
		return ResponseEntity.ok(usuario);
	}

	@GetMapping("/me")
	public ResponseEntity<UsuarioResponseDto> buscarMiPerfil(
			@AuthenticationPrincipal Jwt jwt) {
		Number usuarioId = jwt.getClaim("usuarioId");
		return ResponseEntity.ok(
				usuarioService.buscarUsuarioPorId(usuarioId.longValue()));
	}

	@GetMapping("/internal/{id}")
	public ResponseEntity<UsuarioResponseDto> buscarUsuarioInternoPorId(
			@PathVariable @Positive(message = "El id no es valido") Long id) {
		return ResponseEntity.ok(usuarioService.buscarUsuarioPorId(id));
	}

	@GetMapping("/admin-base")
	public ResponseEntity<UsuarioResponseDto> buscarAdministradorBase() {
		return ResponseEntity.ok(usuarioService.buscarAdministradorBase());
	}
	
	@GetMapping("/nombre/{nombre}")
	public ResponseEntity<List<UsuarioResponseDto>> buscarPorNombre(
			@PathVariable @NotBlank @Size(max = 100) String nombre) {
		List<UsuarioResponseDto> usuarios = usuarioService.buscarPorNombre(nombre);
		return ResponseEntity.ok(usuarios);
	}
	
	@GetMapping("/email/{email}")
	public ResponseEntity<List<UsuarioResponseDto>> buscarPorEmail(
			@PathVariable @Email String email) {
		List<UsuarioResponseDto> usuarios = usuarioService.buscarPorEmail(email);
		return ResponseEntity.ok(usuarios);
	}
	
	@GetMapping("/telefono/{telefono}")
	public ResponseEntity<List<UsuarioResponseDto>> buscarPorTelefono(
			@PathVariable @Pattern(regexp = "^[0-9]{10}$") String telefono) {
		List<UsuarioResponseDto> usuarios = usuarioService.buscarPorTelefono(telefono);
		return ResponseEntity.ok(usuarios);
	}
	
	@GetMapping("/activos")
	public ResponseEntity<List<UsuarioResponseDto>> listarUsuariosActivos (){
		List<UsuarioResponseDto> usuarios = usuarioService.listarPorEstatus(true);
		return ResponseEntity.ok(usuarios);
	}
	
	//Modificar usuario
	@PutMapping("{id}")
	public ResponseEntity<UsuarioRequestDto> modificarUsuario(
			@PathVariable @Positive(message = "El id no es valido") Long id,
			@Valid @RequestBody UsuarioRequestDto dto){
		UsuarioRequestDto usuario = usuarioService.modificarUsuario(id, dto);
		return ResponseEntity.ok(usuario);
	}
	
	//Eliminar usuario
	@DeleteMapping("{id}")
	public ResponseEntity<String> eliminarUsuario(
			@PathVariable @Positive(message = "El id no es valido") Long id){
		usuarioService.eliminarUsuario(id);
		return ResponseEntity.ok("Usuario eliminado correctamente");
	}
	
}
