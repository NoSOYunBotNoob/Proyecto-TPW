package eventoitch.usuarios.service.impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import eventoitch.usuarios.dto.request.UsuarioRequestDto;
import eventoitch.usuarios.dto.response.UsuarioResponseDto;
import eventoitch.usuarios.entity.Usuario;
import eventoitch.usuarios.enums.TipoUsuario;
import eventoitch.usuarios.mapper.UsuarioMapper;
import eventoitch.usuarios.repository.DocenteRepository;
import eventoitch.usuarios.repository.EstudianteRepository;
import eventoitch.usuarios.repository.UsuarioRepository;
import eventoitch.usuarios.service.UsuarioService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UsuarioServiceImpl implements UsuarioService {

	private static final List<TipoUsuario> TIPOS_ORGANIZADORES = List.of(
			TipoUsuario.ESTUDIANTE_ORGANIZADOR,
			TipoUsuario.DOCENTE_ORGANIZADOR,
			TipoUsuario.ADMINISTRADOR);

	private final UsuarioRepository usuarioRepository;
	private final FotoUsuarioService fotos;
	private final EstudianteRepository estudianteRepository;
	private final DocenteRepository docenteRepository;

	@Value("${admin.user.email}")
	private String adminEmail;

	@Override
	@Transactional
	public UsuarioResponseDto crearUsuario(UsuarioRequestDto dto) {
		if (usuarioRepository.existsByEmail(dto.getEmail())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El correo electronico ya esta registrado");
		}
		Usuario usuario = UsuarioMapper.mapToUsuario(dto);
		usuario.setEstatus(true);
		usuario.setTipoUsuario(TipoUsuario.GENERAL_INVITADO);
		return UsuarioMapper.mapToUsuarioResponseDto(guardarUsuario(usuario));
	}

	@Override
	public List<UsuarioResponseDto> listarTodosUsuarios() {
		return usuarioRepository.findAll().stream()
				.map(UsuarioMapper::mapToUsuarioResponseDto)
				.collect(Collectors.toList());
	}

	@Override
	public UsuarioResponseDto buscarUsuarioPorId(Long usuarioId) {
		return UsuarioMapper.mapToUsuarioResponseDto(buscarUsuario(usuarioId));
	}

	@Override
	public UsuarioResponseDto buscarAdministradorBase() {
		Usuario administrador = usuarioRepository.findFirstByEmail(adminEmail)
				.filter(usuario -> usuario.getTipoUsuario() == TipoUsuario.ADMINISTRADOR)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"El usuario administrador base no existe"));
		return UsuarioMapper.mapToUsuarioResponseDto(administrador);
	}

	@Override
	public List<UsuarioResponseDto> buscarPorNombre(String nombre) {
		return usuarioRepository.findByNombre(nombre).stream()
				.map(UsuarioMapper::mapToUsuarioResponseDto)
				.collect(Collectors.toList());
	}

	@Override
	public List<UsuarioResponseDto> buscarPorEmail(String email) {
		return usuarioRepository.findByEmail(email).stream()
				.map(UsuarioMapper::mapToUsuarioResponseDto)
				.collect(Collectors.toList());
	}

	@Override
	public List<UsuarioResponseDto> buscarPorTelefono(String telefono) {
		return usuarioRepository.findByTelefono(telefono).stream()
				.map(UsuarioMapper::mapToUsuarioResponseDto)
				.collect(Collectors.toList());
	}

	@Override
	public List<UsuarioResponseDto> listarPorEstatus(Boolean estatus) {
		return usuarioRepository.findByEstatus(estatus).stream()
				.map(UsuarioMapper::mapToUsuarioResponseDto)
				.collect(Collectors.toList());
	}

	@Override
	public List<UsuarioResponseDto> listarOrganizadoresActivos() {
		return usuarioRepository.findByTipoUsuarioInAndEstatus(TIPOS_ORGANIZADORES, true)
				.stream()
				.map(UsuarioMapper::mapToUsuarioResponseDto)
				.collect(Collectors.toList());
	}

	@Override
	public UsuarioResponseDto buscarOrganizadorActivoPorId(Long usuarioId) {
		Usuario organizador = usuarioRepository.findByUsuarioIdAndEstatus(usuarioId, true)
				.filter(usuario -> TIPOS_ORGANIZADORES.contains(usuario.getTipoUsuario()))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"El organizador no existe, esta inactivo o no tiene un tipo organizador"));
		return UsuarioMapper.mapToUsuarioResponseDto(organizador);
	}

	@Override
	@Transactional
	public UsuarioResponseDto convertirEnOrganizador(Long usuarioId) {
		Usuario usuario = bloquearUsuario(usuarioId);
		if (!Boolean.TRUE.equals(usuario.getEstatus())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"El usuario debe estar activo para ser organizador");
		}
		switch (usuario.getTipoUsuario()) {
		case ESTUDIANTE:
			if (!estudianteRepository.existsById(usuarioId) || docenteRepository.existsById(usuarioId)) {
				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"El perfil academico no corresponde al tipo Estudiante");
			}
			usuario.setTipoUsuario(TipoUsuario.ESTUDIANTE_ORGANIZADOR);
			break;
		case DOCENTE:
			if (!docenteRepository.existsById(usuarioId) || estudianteRepository.existsById(usuarioId)) {
				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"El perfil academico no corresponde al tipo Docente");
			}
			usuario.setTipoUsuario(TipoUsuario.DOCENTE_ORGANIZADOR);
			break;
		default:
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Solo estudiantes y docentes regulares pueden convertirse en organizadores");
		}
		return UsuarioMapper.mapToUsuarioResponseDto(guardarUsuario(usuario));
	}

	@Override
	@Transactional
	public UsuarioResponseDto modificarUsuario(Long usuarioId, UsuarioRequestDto dto) {
		Usuario usuario = bloquearUsuario(usuarioId);
		if (usuario.getTipoUsuario() != TipoUsuario.GENERAL_INVITADO
				&& usuario.getTipoUsuario() != TipoUsuario.ADMINISTRADOR) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Los datos del estudiante o docente deben modificarse en su endpoint correspondiente");
		}
		if (usuarioRepository.existsByEmailAndUsuarioIdNot(dto.getEmail(), usuarioId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El correo electronico ya esta registrado");
		}
		usuario.setNombre(dto.getNombre());
		usuario.setApellidos(dto.getApellidos());
		usuario.setEmail(dto.getEmail());
		usuario.setTelefono(dto.getTelefono());
		return UsuarioMapper.mapToUsuarioResponseDto(guardarUsuario(usuario));
	}

	@Override
	@Transactional
	public void eliminarUsuario(Long usuarioId) {
		Usuario usuario = bloquearUsuario(usuarioId);
		fotos.eliminar(usuarioId);
		usuario.setEstatus(false);
		usuarioRepository.save(usuario);
	}

	private Usuario buscarUsuario(Long usuarioId) {
		return usuarioRepository.findById(usuarioId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"El usuario con el id: " + usuarioId + " no existe"));
	}

	private Usuario guardarUsuario(Usuario usuario) {
		try {
			return usuarioRepository.saveAndFlush(usuario);
		} catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Los datos del usuario entran en conflicto con un registro existente", ex);
		}
	}

    @Override
    @Transactional
    public UsuarioResponseDto crearUsuario(UsuarioRequestDto dto, org.springframework.web.multipart.MultipartFile foto) {
        UsuarioResponseDto creado=crearUsuario(dto);
        fotos.guardar(creado.getUsuarioId(),foto);
        return UsuarioMapper.mapToUsuarioResponseDto(buscarUsuario(creado.getUsuarioId()));
    }

    private Usuario bloquearUsuario(Long usuarioId) {
        return usuarioRepository.buscarParaFoto(usuarioId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"El usuario no existe"));
    }
}
