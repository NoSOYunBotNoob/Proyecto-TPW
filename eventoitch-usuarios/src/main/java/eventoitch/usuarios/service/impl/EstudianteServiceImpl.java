package eventoitch.usuarios.service.impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import eventoitch.usuarios.dto.request.EstudianteRequestDto;
import eventoitch.usuarios.dto.request.UsuarioRequestDto;
import eventoitch.usuarios.dto.response.EstudianteResponseDto;
import eventoitch.usuarios.entity.Estudiante;
import eventoitch.usuarios.entity.Usuario;
import eventoitch.usuarios.enums.TipoUsuario;
import eventoitch.usuarios.mapper.EstudianteMapper;
import eventoitch.usuarios.repository.EstudianteRepository;
import eventoitch.usuarios.repository.UsuarioRepository;
import eventoitch.usuarios.service.EstudianteService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EstudianteServiceImpl implements EstudianteService {

	private final EstudianteRepository estudianteRepository;
	private final UsuarioRepository usuarioRepository;
	private final FotoUsuarioService fotos;

	@Override
	@Transactional
	public EstudianteResponseDto crearEstudiante(EstudianteRequestDto dto) {
		if (estudianteRepository.existsByNumeroControl(dto.getNumeroControl())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El numero de control ya esta registrado");
		}
		if (usuarioRepository.existsByEmail(dto.getUsuario().getEmail())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El correo electronico ya esta registrado");
		}
		Estudiante estudiante = EstudianteMapper.mapToEstudiante(dto);
		estudiante.getUsuario().setEstatus(true);
		estudiante.getUsuario().setTipoUsuario(TipoUsuario.ESTUDIANTE);
		return EstudianteMapper.mapToEstudianteResponseDto(guardarEstudiante(estudiante));
	}

	@Override
	public List<EstudianteResponseDto> listarTodosEstudiantes() {
		return estudianteRepository.findAll().stream()
				.map(EstudianteMapper::mapToEstudianteResponseDto)
				.collect(Collectors.toList());
	}

	@Override
	public EstudianteResponseDto buscarEstudiantePorId(Long usuarioId) {
		return EstudianteMapper.mapToEstudianteResponseDto(buscarEstudiante(usuarioId));
	}

	@Override
	public List<EstudianteResponseDto> listarPorEstatus(Boolean estatus) {
		return estudianteRepository.findByUsuarioEstatus(estatus).stream()
				.map(EstudianteMapper::mapToEstudianteResponseDto)
				.collect(Collectors.toList());
	}

	@Override
	@Transactional
	public EstudianteResponseDto modificarEstudiante(Long usuarioId, EstudianteRequestDto dto) {
		bloquearUsuario(usuarioId);
		Estudiante estudiante = buscarEstudiante(usuarioId);
		if (estudianteRepository.existsByNumeroControlAndUsuarioIdNot(dto.getNumeroControl(), usuarioId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El numero de control ya esta registrado");
		}
		if (usuarioRepository.existsByEmailAndUsuarioIdNot(dto.getUsuario().getEmail(), usuarioId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El correo electronico ya esta registrado");
		}
		Usuario usuario = estudiante.getUsuario();
		UsuarioRequestDto datosUsuario = dto.getUsuario();
		estudiante.setNumeroControl(dto.getNumeroControl());
		usuario.setNombre(datosUsuario.getNombre());
		usuario.setApellidos(datosUsuario.getApellidos());
		usuario.setEmail(datosUsuario.getEmail());
		usuario.setTelefono(datosUsuario.getTelefono());
		return EstudianteMapper.mapToEstudianteResponseDto(guardarEstudiante(estudiante));
	}

	@Override
	@Transactional
	public void eliminarEstudiante(Long usuarioId) {
		bloquearUsuario(usuarioId);
		Estudiante estudiante = buscarEstudiante(usuarioId);
		Usuario usuario = estudiante.getUsuario();
		fotos.eliminar(usuarioId);
		usuario.setEstatus(false);
		usuarioRepository.save(usuario);
	}

	private Estudiante buscarEstudiante(Long usuarioId) {
		Estudiante estudiante = estudianteRepository.findById(usuarioId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"El estudiante con el id: " + usuarioId + " no existe"));
		TipoUsuario tipo = estudiante.getUsuario().getTipoUsuario();
		if (tipo != TipoUsuario.ESTUDIANTE && tipo != TipoUsuario.ESTUDIANTE_ORGANIZADOR) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El perfil Estudiante no corresponde al tipo de usuario");
		}
		return estudiante;
	}

	private Estudiante guardarEstudiante(Estudiante estudiante) {
		try {
			Usuario usuario = usuarioRepository.saveAndFlush(estudiante.getUsuario());
			estudiante.setUsuario(usuario);
			return estudianteRepository.saveAndFlush(estudiante);
		} catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El correo o numero de control entra en conflicto con un registro existente", ex);
		}
	}

    private void bloquearUsuario(Long usuarioId) {
        usuarioRepository.buscarParaFoto(usuarioId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"El usuario no existe"));
    }
}
