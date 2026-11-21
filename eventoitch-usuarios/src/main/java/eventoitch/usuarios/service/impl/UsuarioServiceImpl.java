package eventoitch.usuarios.service.impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import eventoitch.usuarios.dto.request.UsuarioRequestDto;
import eventoitch.usuarios.dto.response.UsuarioResponseDto;
import eventoitch.usuarios.entity.Usuario;
import eventoitch.usuarios.enums.CategoriaUsuario;
import eventoitch.usuarios.mapper.UsuarioMapper;
import eventoitch.usuarios.repository.UsuarioRepository;
import eventoitch.usuarios.service.UsuarioService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UsuarioServiceImpl implements UsuarioService{
	
	private final UsuarioRepository usuarioRepository;
	@Value("${admin.user.email}")
	private String adminEmail;
	
	//Crear usuario
	@Override
	public UsuarioRequestDto crearUsuario(UsuarioRequestDto dto) {
		// TODO Auto-generated method stub
		if (usuarioRepository.existsByEmail(dto.getEmail())) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"El correo electronico ya esta registrado");
		}
		Usuario usuario = UsuarioMapper.mapToUsuario(dto);
		usuario.setEstatus(true);
		usuario.setCategoriaUsuario(CategoriaUsuario.General);
		Usuario nuevoUsuario = usuarioRepository.save(usuario);
		System.out.println("Id:\n" + nuevoUsuario.getUsuarioId());
		return UsuarioMapper.mapToUsuarioRequestDto(nuevoUsuario);
	}
	
	//Listar/Buscar usuarios
	@Override
	public List<UsuarioResponseDto> listarTodosUsuarios() {
		// TODO Auto-generated method stub
		List<Usuario> usuarios = usuarioRepository.findAll();
		return usuarios.stream().map(
				(usuario) -> UsuarioMapper.mapToUsuarioResponseDto(usuario))
				.collect(Collectors.toList());
	}
	
	@Override
	public UsuarioResponseDto buscarUsuarioPorId(Long usuarioId) {
		// TODO Auto-generated method stub
		Usuario usuario = buscarUsuario(usuarioId);
		return UsuarioMapper.mapToUsuarioResponseDto(usuario);
	}

	@Override
	public UsuarioResponseDto buscarAdministradorBase() {
		Usuario administrador = usuarioRepository.findFirstByEmail(adminEmail)
				.filter((usuario) -> usuario.getCategoriaUsuario()
						== CategoriaUsuario.Administrador)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"El usuario administrador base no existe"));
		return UsuarioMapper.mapToUsuarioResponseDto(administrador);
	}
	
	@Override
	public List<UsuarioResponseDto> buscarPorNombre(String nombre) {
		List<Usuario> usuarios = usuarioRepository.findByNombre(nombre);
		return usuarios.stream().map(
				(usuario) -> UsuarioMapper.mapToUsuarioResponseDto(usuario))
				.collect(Collectors.toList());
	}
	
	@Override
	public List<UsuarioResponseDto> buscarPorEmail(String email) {
		List<Usuario> usuarios = usuarioRepository.findByEmail(email);
		return usuarios.stream().map(
				(usuario) -> UsuarioMapper.mapToUsuarioResponseDto(usuario))
				.collect(Collectors.toList());
	}
	
	@Override
	public List<UsuarioResponseDto> buscarPorTelefono(String telefono) {
		List<Usuario> usuarios = usuarioRepository.findByTelefono(telefono);
		return usuarios.stream().map(
				(usuario) -> UsuarioMapper.mapToUsuarioResponseDto(usuario))
				.collect(Collectors.toList());
	}
	
	//Listar por estatus
	@Override
	public List<UsuarioResponseDto> listarPorEstatus(Boolean estatus) {
		// TODO Auto-generated method stub
		List<Usuario> usuarios = usuarioRepository.findByEstatus(estatus);
		return usuarios.stream().map(
				(usuario) -> UsuarioMapper.mapToUsuarioResponseDto(usuario))
				.collect(Collectors.toList());
	}
	
	// Modificar usuarios
	@Override
	public UsuarioRequestDto modificarUsuario(Long usuarioId, UsuarioRequestDto dto) {
		// TODO Auto-generated method stub
		Usuario usuario = buscarUsuario(usuarioId);
		validarCategoriaSinEspecializacion(usuario.getCategoriaUsuario());
		if (usuarioRepository.existsByEmailAndUsuarioIdNot(dto.getEmail(), usuarioId)) {
			throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"El correo electronico ya esta registrado");
		}
		usuario.setNombre(dto.getNombre());
		usuario.setApellidos(dto.getApellidos());
		usuario.setEmail(dto.getEmail());
		usuario.setTelefono(dto.getTelefono());
		usuario.setFotografia(dto.getFotografia());
		
		Usuario usuarioModificado = usuarioRepository.save(usuario);
		return UsuarioMapper.mapToUsuarioRequestDto(usuarioModificado);
	}
	
	//Eliminar usuarios
	@Override
	public void eliminarUsuario(Long usuarioId) {
		// TODO Auto-generated method stub
		Usuario usuario = buscarUsuario(usuarioId);
		usuario.setEstatus(false);
		usuarioRepository.save(usuario);
		System.out.println("Usuario:" + usuario.getNombre() + "\n"
				+ "Estatus: " + usuario.getEstatus());
		System.out.println("Usuario con id: " + usuarioId +
				" eliminado correctamente");
	}
	
	private Usuario buscarUsuario(Long usuarioId) {
		return usuarioRepository.findById(usuarioId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"El usuario con el id: " + usuarioId + 
						" no existe"));
	}

	private void validarCategoriaSinEspecializacion(CategoriaUsuario categoriaUsuario) {
		if (categoriaUsuario == CategoriaUsuario.Docente
				|| categoriaUsuario == CategoriaUsuario.Estudiante) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"La categoria Docente o Estudiante debe registrarse en su endpoint correspondiente");
		}
	}
	
}
