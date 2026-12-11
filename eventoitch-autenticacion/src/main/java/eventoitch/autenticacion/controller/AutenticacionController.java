package eventoitch.autenticacion.controller;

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

import eventoitch.autenticacion.dto.request.AutenticacionRequestDto;
import eventoitch.autenticacion.dto.request.CredencialesRequestDto;
import eventoitch.autenticacion.dto.request.LoginRequestDto;
import eventoitch.autenticacion.dto.request.RegistroPublicoRequestDto;
import eventoitch.autenticacion.dto.response.AutenticacionResponseDto;
import eventoitch.autenticacion.dto.response.LoginResponseDto;
import eventoitch.autenticacion.dto.response.RegistroPublicoResponseDto;
import eventoitch.autenticacion.service.AutenticacionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;

@RestController
@RequestMapping("/api/autenticaciones")
@AllArgsConstructor
public class AutenticacionController {
	
	private AutenticacionService autenticacionService;
	
	//Crear autenticacion
	@PostMapping
	public ResponseEntity<AutenticacionResponseDto> crearAutenticacion(
			@Valid @RequestBody AutenticacionRequestDto dto){
		AutenticacionResponseDto nuevaAutenticacion =
				autenticacionService.crearAutenticacion(dto);
		return new ResponseEntity<>(nuevaAutenticacion, HttpStatus.CREATED);
	}
	
	//Listar/Buscar autenticaciones
	@GetMapping
	public ResponseEntity<List<AutenticacionResponseDto>>
			listarTodasAutenticaciones (){
		List<AutenticacionResponseDto> autenticaciones =
				autenticacionService.listarTodasAutenticaciones();
		return ResponseEntity.ok(autenticaciones);
	}
	
	@GetMapping("{id}")
	public ResponseEntity<AutenticacionResponseDto> buscarAutenticacionPorId(
			@PathVariable @Positive(message = "El id no es valido") Long id) {
		AutenticacionResponseDto autenticacion =
				autenticacionService.buscarAutenticacionPorId(id);
		return ResponseEntity.ok(autenticacion);
	}

	@GetMapping("/me")
	public ResponseEntity<AutenticacionResponseDto> buscarMiAutenticacion(
			@AuthenticationPrincipal Jwt jwt) {
		Number usuarioId = jwt.getClaim("usuarioId");
		return ResponseEntity.ok(autenticacionService
				.buscarMiAutenticacion(usuarioId.longValue()));
	}
	
	//Modificar autenticacion
	@PutMapping("{id}")
	public ResponseEntity<AutenticacionResponseDto> modificarAutenticacion(
			@PathVariable @Positive(message = "El id no es valido") Long id,
			@Valid @RequestBody AutenticacionRequestDto dto){
		AutenticacionResponseDto autenticacion =
				autenticacionService.modificarAutenticacion(id, dto);
		return ResponseEntity.ok(autenticacion);
	}

	@PutMapping("/me")
	public ResponseEntity<AutenticacionResponseDto> modificarMiAutenticacion(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody CredencialesRequestDto dto) {
		Number usuarioId = jwt.getClaim("usuarioId");
		return ResponseEntity.ok(autenticacionService
				.modificarMiAutenticacion(usuarioId.longValue(), dto));
	}
	
	//Eliminar autenticacion
	@DeleteMapping("{id}")
	public ResponseEntity<String> eliminarAutenticacion(
			@PathVariable @Positive(message = "El id no es valido") Long id){
		autenticacionService.eliminarAutenticacion(id);
		return ResponseEntity.ok("Autenticacion eliminada correctamente");
	}
	
	@PostMapping("/logout")
    public ResponseEntity<Void> cerrarSesion(@AuthenticationPrincipal Jwt jwt) {
        autenticacionService.cerrarSesion(jwt.getId(), eventoitch.autenticacion.security.Identidad.usuarioId());
        return ResponseEntity.noContent().build();
    }
    public record AprobacionRequest(@jakarta.validation.constraints.NotNull Boolean aprobada) {}
    @PutMapping("/{id}/aprobacion")
    public ResponseEntity<AutenticacionResponseDto> aprobar(@PathVariable Long id,@Valid @RequestBody AprobacionRequest dto) {
        return ResponseEntity.ok(autenticacionService.aprobar(id,dto.aprobada()));
    }
    //Iniciar sesion
	@PostMapping("/login")
	public ResponseEntity<LoginResponseDto> iniciarSesion(
			@Valid @RequestBody LoginRequestDto dto){
		LoginResponseDto login = autenticacionService.iniciarSesion(dto);
		return ResponseEntity.ok(login);
	}

	@PostMapping("/registro")
	public ResponseEntity<RegistroPublicoResponseDto> registrarPublico(
			@Valid @RequestBody RegistroPublicoRequestDto dto) {
		RegistroPublicoResponseDto registrado = autenticacionService.registrarPublico(dto);
		return new ResponseEntity<>(registrado, HttpStatus.CREATED);
	}
	
    @PostMapping("/me/solicitud-organizador")
    public ResponseEntity<AutenticacionResponseDto> solicitarOrganizador(@AuthenticationPrincipal Jwt jwt) {
        Number usuarioId = jwt.getClaim("usuarioId");
        return ResponseEntity.ok(autenticacionService.solicitarOrganizador(usuarioId.longValue()));
    }

    @PutMapping("/{id}/solicitud-organizador")
    public ResponseEntity<AutenticacionResponseDto> resolverSolicitudOrganizador(
            @PathVariable @Positive Long id, @Valid @RequestBody AprobacionRequest dto) {
        return ResponseEntity.ok(autenticacionService.resolverSolicitudOrganizador(id, dto.aprobada()));
    }
}
