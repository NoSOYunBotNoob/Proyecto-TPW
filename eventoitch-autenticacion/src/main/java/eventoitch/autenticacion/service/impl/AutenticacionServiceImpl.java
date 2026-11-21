package eventoitch.autenticacion.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import eventoitch.autenticacion.client.UsuarioClient;
import eventoitch.autenticacion.dto.request.AutenticacionRequestDto;
import eventoitch.autenticacion.dto.request.CredencialesRequestDto;
import eventoitch.autenticacion.dto.request.LoginRequestDto;
import eventoitch.autenticacion.dto.response.AutenticacionResponseDto;
import eventoitch.autenticacion.dto.response.LoginResponseDto;
import eventoitch.autenticacion.dto.response.UsuarioResponseDto;
import eventoitch.autenticacion.entity.Autenticacion;
import eventoitch.autenticacion.entity.AutenticacionRol;
import eventoitch.autenticacion.entity.AutenticacionRolId;
import eventoitch.autenticacion.entity.Rol;
import eventoitch.autenticacion.mapper.AutenticacionMapper;
import eventoitch.autenticacion.repository.AutenticacionRepository;
import eventoitch.autenticacion.repository.AutenticacionRolRepository;
import eventoitch.autenticacion.repository.RolRepository;
import eventoitch.autenticacion.security.JwtService;
import eventoitch.autenticacion.service.AutenticacionService;
import feign.FeignException;
import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class AutenticacionServiceImpl implements AutenticacionService{
	
	private AutenticacionRepository autenticacionRepository;
	private RolRepository rolRepository;
	private AutenticacionRolRepository autenticacionRolRepository;
	private UsuarioClient usuarioClient;
	private PasswordEncoder passwordEncoder;
	private JwtService jwtService;
	
	//Crear autenticacion
	@Override
	@Transactional
	public AutenticacionResponseDto crearAutenticacion(AutenticacionRequestDto dto) {
		// TODO Auto-generated method stub
		UsuarioResponseDto usuario = buscarUsuarioActivo(dto.getUsuarioId());
		if (autenticacionRepository.existsByUsuarioId(dto.getUsuarioId())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El usuario ya tiene una cuenta de autenticacion");
		}
		if (autenticacionRepository.existsByUsername(dto.getUsername())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El username ya se encuentra registrado");
		}
		Autenticacion autenticacion = new Autenticacion(
				null,
				dto.getUsuarioId(),
				dto.getUsername(),
				passwordEncoder.encode(dto.getPassword()),
				null,
				new ArrayList<>()
				);
		Autenticacion nuevaAutenticacion = autenticacionRepository.save(autenticacion);
		asignarRolInterno(nuevaAutenticacion, buscarRolActivo("ROLE_USUARIO"));
		String categoriaUsuario = usuario.getCategoriaUsuario();
		if ("Estudiante".equalsIgnoreCase(categoriaUsuario)) {
			asignarRolInterno(nuevaAutenticacion, buscarRolActivo("ROLE_ESTUDIANTE"));
		} else if ("Docente".equalsIgnoreCase(categoriaUsuario)) {
			asignarRolInterno(nuevaAutenticacion, buscarRolActivo("ROLE_DOCENTE"));
		}
		return AutenticacionMapper.mapToAutenticacionResponseDto(nuevaAutenticacion);
	}
	
	//Listar/Buscar autenticaciones
	@Override
	@Transactional(readOnly = true)
	public List<AutenticacionResponseDto> listarTodasAutenticaciones() {
		// TODO Auto-generated method stub
		List<Autenticacion> autenticaciones = autenticacionRepository.findAll();
		return autenticaciones.stream().map(
				(autenticacion) -> AutenticacionMapper
						.mapToAutenticacionResponseDto(autenticacion))
				.collect(Collectors.toList());
	}
	
	@Override
	@Transactional(readOnly = true)
	public AutenticacionResponseDto buscarAutenticacionPorId(Long id) {
		// TODO Auto-generated method stub
		Autenticacion autenticacion = buscarAutenticacion(id);
		return AutenticacionMapper.mapToAutenticacionResponseDto(autenticacion);
	}

	@Override
	@Transactional(readOnly = true)
	public AutenticacionResponseDto buscarMiAutenticacion(Long usuarioId) {
		Autenticacion autenticacion = buscarAutenticacionPorUsuarioId(usuarioId);
		return AutenticacionMapper.mapToAutenticacionResponseDto(autenticacion);
	}
	
	//Modificar autenticacion
	@Override
	@Transactional
	public AutenticacionResponseDto modificarAutenticacion(
			Long id, AutenticacionRequestDto dto) {
		// TODO Auto-generated method stub
		Autenticacion autenticacion = buscarAutenticacion(id);
		if (!autenticacion.getUsername().equals(dto.getUsername())
				&& autenticacionRepository.existsByUsername(dto.getUsername())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El username ya se encuentra registrado");
		}
		autenticacion.setUsername(dto.getUsername());
		if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
			autenticacion.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
		}
		Autenticacion autenticacionModificada =
				autenticacionRepository.save(autenticacion);
		return AutenticacionMapper.mapToAutenticacionResponseDto(
				autenticacionModificada);
	}

	@Override
	@Transactional
	public AutenticacionResponseDto modificarMiAutenticacion(
			Long usuarioId, CredencialesRequestDto dto) {
		Autenticacion autenticacion = buscarAutenticacionPorUsuarioId(usuarioId);
		if (!passwordEncoder.matches(
				dto.getPasswordActual(), autenticacion.getPasswordHash())) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
					"La contrasena actual es incorrecta");
		}
		if (!autenticacion.getUsername().equals(dto.getUsername())
				&& autenticacionRepository.existsByUsername(dto.getUsername())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El username ya se encuentra registrado");
		}
		autenticacion.setUsername(dto.getUsername());
		if (dto.getPasswordNueva() != null
				&& !dto.getPasswordNueva().isBlank()) {
			autenticacion.setPasswordHash(
					passwordEncoder.encode(dto.getPasswordNueva()));
		}
		Autenticacion autenticacionModificada =
				autenticacionRepository.save(autenticacion);
		return AutenticacionMapper.mapToAutenticacionResponseDto(
				autenticacionModificada);
	}
	
	//Eliminar autenticacion
	@Override
	public void eliminarAutenticacion(Long id) {
		// TODO Auto-generated method stub
		Autenticacion autenticacion = buscarAutenticacion(id);
		autenticacionRepository.delete(autenticacion);
		System.out.println("Autenticacion con id: " + id
				+ " eliminada correctamente");
	}
	
	//Iniciar sesion
	@Override
	@Transactional
	public LoginResponseDto iniciarSesion(LoginRequestDto dto) {
		Autenticacion autenticacion = autenticacionRepository
				.findByUsername(dto.getUsername())
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.UNAUTHORIZED,
						"Credenciales incorrectas"));
		if (!passwordEncoder.matches(dto.getPassword(),
				autenticacion.getPasswordHash())) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
					"Credenciales incorrectas");
		}
		buscarUsuarioActivo(autenticacion.getUsuarioId());
		List<String> roles = autenticacion.getAutenticacionRoles().stream()
				.filter((autenticacionRol) -> autenticacionRol.getRol().getActivo())
				.map((autenticacionRol) -> autenticacionRol.getRol().getNombre())
				.collect(Collectors.toList());
		if (roles.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN,
					"La cuenta no tiene roles activos");
		}
		String token = jwtService.generarToken(autenticacion, roles);
		autenticacion.setUltimoAcceso(LocalDateTime.now());
		autenticacionRepository.save(autenticacion);
		return new LoginResponseDto(token, "Bearer",
				jwtService.calcularExpiracion(), autenticacion.getUsuarioId(), roles);
	}
	
	//Asignar/Eliminar roles
	@Override
	@Transactional
	public AutenticacionResponseDto asignarRol(Long autenticacionId, Long rolId) {
		Autenticacion autenticacion = buscarAutenticacion(autenticacionId);
		Rol rol = buscarRol(rolId);
		if (!rol.getActivo()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"No se puede asignar un rol inactivo");
		}
		AutenticacionRolId id = new AutenticacionRolId(autenticacionId, rolId);
		if (autenticacionRolRepository.existsById(id)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El rol ya se encuentra asignado");
		}
		asignarRolInterno(autenticacion, rol);
		return AutenticacionMapper.mapToAutenticacionResponseDto(autenticacion);
	}
	
	@Override
	@Transactional
	public AutenticacionResponseDto eliminarRol(Long autenticacionId, Long rolId) {
		Autenticacion autenticacion = buscarAutenticacion(autenticacionId);
		AutenticacionRolId id = new AutenticacionRolId(autenticacionId, rolId);
		AutenticacionRol autenticacionRol = autenticacionRolRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"El rol no se encuentra asignado"));
		autenticacion.getAutenticacionRoles().remove(autenticacionRol);
		autenticacionRolRepository.delete(autenticacionRol);
		return AutenticacionMapper.mapToAutenticacionResponseDto(autenticacion);
	}
	
	private Autenticacion buscarAutenticacion(Long id) {
		return autenticacionRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"La autenticacion con el id: " + id
						+ " no existe"));
	}

	private Autenticacion buscarAutenticacionPorUsuarioId(Long usuarioId) {
		return autenticacionRepository.findByUsuarioId(usuarioId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"La autenticacion del usuario no existe"));
	}
	
	private Rol buscarRol(Long id) {
		return rolRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"El rol con el id: " + id + " no existe"));
	}
	
	private Rol buscarRolActivo(String nombre) {
		Rol rol = rolRepository.findByNombre(nombre)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.INTERNAL_SERVER_ERROR,
						"El rol " + nombre + " no se encuentra configurado"));
		if (!rol.getActivo()) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
					"El rol " + nombre + " se encuentra inactivo");
		}
		return rol;
	}
	
	private UsuarioResponseDto buscarUsuarioActivo(Long usuarioId) {
		try {
			UsuarioResponseDto usuario = usuarioClient.buscarUsuarioPorId(usuarioId);
			if (usuario==null || !usuarioId.equals(usuario.getUsuarioId())) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Respuesta de Usuarios incompatible");
if (!Boolean.TRUE.equals(usuario.getEstatus())) {
				throw new ResponseStatusException(HttpStatus.FORBIDDEN,
						"El usuario se encuentra inactivo");
			}
			return usuario;
		} catch (FeignException.NotFound exception) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"El usuario con el id: " + usuarioId + " no existe");
		} catch (FeignException exception) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"No fue posible consultar el microservicio de usuarios");
		}
	}
	
	private void asignarRolInterno(Autenticacion autenticacion, Rol rol) {
		AutenticacionRol autenticacionRol = new AutenticacionRol(
				new AutenticacionRolId(autenticacion.getId(), rol.getId()),
				autenticacion,
				rol
				);
		AutenticacionRol nuevaAutenticacionRol =
				autenticacionRolRepository.save(autenticacionRol);
		autenticacion.getAutenticacionRoles().add(nuevaAutenticacionRol);
	}
	
}



