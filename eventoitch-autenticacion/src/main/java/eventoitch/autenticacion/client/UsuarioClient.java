package eventoitch.autenticacion.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import eventoitch.autenticacion.dto.request.RegistroUsuarioInternoRequestDto;
import eventoitch.autenticacion.dto.response.RegistroUsuarioInternoResponseDto;
import eventoitch.autenticacion.dto.response.UsuarioResponseDto;

@FeignClient(
		name = "eventoitch-usuarios")
public interface UsuarioClient {
	
	@GetMapping("/api/usuarios/internal/{id}")
	UsuarioResponseDto buscarUsuarioPorId(@PathVariable Long id);

    @PutMapping("/api/usuarios/{id}/organizador")
    UsuarioResponseDto convertirEnOrganizador(@PathVariable Long id);

	@GetMapping("/api/usuarios/admin-base")
	UsuarioResponseDto buscarAdministradorBase();

    @PostMapping("/api/usuarios/admin-base")
    UsuarioResponseDto inicializarAdministradorBase();

    @PostMapping("/api/usuarios/internal/registro/validar")
    void validarDisponibilidadRegistro(@RequestBody RegistroUsuarioInternoRequestDto dto);

    @PostMapping("/api/usuarios/internal/registro")
    RegistroUsuarioInternoResponseDto registrarUsuarioInterno(@RequestBody RegistroUsuarioInternoRequestDto dto);

    @DeleteMapping("/api/usuarios/internal/registro/{id}")
    void revertirRegistroInterno(@PathVariable Long id);
	
}
