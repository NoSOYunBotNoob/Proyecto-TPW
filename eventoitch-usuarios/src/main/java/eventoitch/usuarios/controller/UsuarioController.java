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

import eventoitch.usuarios.dto.request.RegistroUsuarioInternoRequestDto;
import eventoitch.usuarios.dto.request.UsuarioRequestDto;
import eventoitch.usuarios.dto.response.RegistroUsuarioInternoResponseDto;
import eventoitch.usuarios.dto.response.UsuarioResponseDto;
import eventoitch.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

	private final UsuarioService usuarioService;

	@PostMapping(consumes = org.springframework.http.MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<UsuarioResponseDto> crearUsuario(@Valid @RequestBody UsuarioRequestDto dto) {
		return new ResponseEntity<>(usuarioService.crearUsuario(dto), HttpStatus.CREATED);
	}

    @PostMapping(consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UsuarioResponseDto> crearConFoto(
            @Valid @org.springframework.web.bind.annotation.RequestPart("usuario") UsuarioRequestDto dto,
            @org.springframework.web.bind.annotation.RequestPart("foto") org.springframework.web.multipart.MultipartFile foto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.crearUsuario(dto, foto));
    }

	@GetMapping
	public ResponseEntity<List<UsuarioResponseDto>> listarTodosUsuarios() {
		return ResponseEntity.ok(usuarioService.listarTodosUsuarios());
	}

	@GetMapping("/{id}")
	public ResponseEntity<UsuarioResponseDto> buscarUsuarioPorId(
			@PathVariable("id") @Positive(message = "El id no es valido") Long id) {
		return ResponseEntity.ok(usuarioService.buscarUsuarioPorId(id));
	}

	@GetMapping("/internal/{id}")
	public ResponseEntity<UsuarioResponseDto> buscarUsuarioInternoPorId(
			@PathVariable("id") @Positive(message = "El id no es valido") Long id) {
		return ResponseEntity.ok(usuarioService.buscarUsuarioPorId(id));
	}

	@PostMapping("/internal/registro/validar")
	public ResponseEntity<Void> validarDisponibilidadRegistro(
			@Valid @RequestBody RegistroUsuarioInternoRequestDto dto) {
		usuarioService.validarDisponibilidadRegistro(dto);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/internal/registro")
	public ResponseEntity<RegistroUsuarioInternoResponseDto> registrarPersonaPublica(
			@Valid @RequestBody RegistroUsuarioInternoRequestDto dto) {
		return new ResponseEntity<>(usuarioService.registrarPersonaPublica(dto), HttpStatus.CREATED);
	}

	@DeleteMapping("/internal/registro/{id}")
	public ResponseEntity<Void> revertirRegistroPublico(
			@PathVariable("id") @Positive(message = "El id no es valido") Long id) {
		usuarioService.revertirRegistroPublico(id);
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/admin-base")
	public ResponseEntity<UsuarioResponseDto> buscarAdministradorBase() {
		return ResponseEntity.ok(usuarioService.buscarAdministradorBase());
	}

    @PostMapping("/admin-base")
    public ResponseEntity<UsuarioResponseDto> inicializarAdministradorBase() {
        return ResponseEntity.ok(usuarioService.inicializarAdministradorBase());
    }

	@GetMapping("/nombre/{nombre}")
	public ResponseEntity<List<UsuarioResponseDto>> buscarPorNombre(
			@PathVariable("nombre") @NotBlank @Size(max = 100) String nombre) {
		return ResponseEntity.ok(usuarioService.buscarPorNombre(nombre));
	}

	@GetMapping("/email/{email}")
	public ResponseEntity<List<UsuarioResponseDto>> buscarPorEmail(
			@PathVariable("email") @Email String email) {
		return ResponseEntity.ok(usuarioService.buscarPorEmail(email));
	}

	@GetMapping("/telefono/{telefono}")
	public ResponseEntity<List<UsuarioResponseDto>> buscarPorTelefono(
			@PathVariable("telefono") @Pattern(regexp = "^[0-9]{10}$") String telefono) {
		return ResponseEntity.ok(usuarioService.buscarPorTelefono(telefono));
	}

	@GetMapping("/activos")
	public ResponseEntity<List<UsuarioResponseDto>> listarUsuariosActivos() {
		return ResponseEntity.ok(usuarioService.listarPorEstatus(true));
	}

	@GetMapping("/organizadores")
	public ResponseEntity<List<UsuarioResponseDto>> listarOrganizadoresActivos() {
		return ResponseEntity.ok(usuarioService.listarOrganizadoresActivos());
	}

	@GetMapping("/organizadores/{id}")
	public ResponseEntity<UsuarioResponseDto> buscarOrganizadorActivoPorId(
			@PathVariable("id") @Positive(message = "El id no es valido") Long id) {
		return ResponseEntity.ok(usuarioService.buscarOrganizadorActivoPorId(id));
	}

	@PutMapping("/{id}/organizador")
	public ResponseEntity<UsuarioResponseDto> convertirEnOrganizador(
			@PathVariable("id") @Positive(message = "El id no es valido") Long id) {
		return ResponseEntity.ok(usuarioService.convertirEnOrganizador(id));
	}

	@PutMapping("/{id}")
	public ResponseEntity<UsuarioResponseDto> modificarUsuario(
			@PathVariable("id") @Positive(message = "El id no es valido") Long id,
			@Valid @RequestBody UsuarioRequestDto dto) {
		return ResponseEntity.ok(usuarioService.modificarUsuario(id, dto));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<String> eliminarUsuario(
			@PathVariable("id") @Positive(message = "El id no es valido") Long id) {
		usuarioService.eliminarUsuario(id);
		return ResponseEntity.ok("Usuario eliminado correctamente");
	}

	@GetMapping("/me")
	public ResponseEntity<UsuarioResponseDto> buscarMiPerfil() {
        return ResponseEntity.ok(usuarioService.buscarUsuarioPorId(eventoitch.usuarios.security.Identidad.usuarioId()));
    }
}
