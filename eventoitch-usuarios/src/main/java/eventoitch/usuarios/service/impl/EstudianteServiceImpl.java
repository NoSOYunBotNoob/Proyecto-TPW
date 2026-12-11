package eventoitch.usuarios.service.impl;

import java.util.List;
import eventoitch.usuarios.client.SesionesAutenticacionClient;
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
    private final SesionesAutenticacionClient sesiones;
	private final FotoUsuarioService fotos;

	@Override
	@Transactional
	public EstudianteResponseDto crearEstudiante(EstudianteRequestDto dto) {
		String email = ValidacionUnicidadUsuario.normalizarTexto(dto.getUsuario().getEmail());
		String numeroControl = ValidacionUnicidadUsuario.normalizarTexto(dto.getNumeroControl());
		ValidacionUnicidadUsuario.validarEstudianteDisponible(
				usuarioRepository, estudianteRepository, email, numeroControl);
		Estudiante estudiante = EstudianteMapper.mapToEstudiante(dto);
		estudiante.setNumeroControl(numeroControl);
		estudiante.getUsuario().setNombre(ValidacionUnicidadUsuario.normalizarTexto(dto.getUsuario().getNombre()));
		estudiante.getUsuario().setApellidos(ValidacionUnicidadUsuario.normalizarTexto(dto.getUsuario().getApellidos()));
		estudiante.getUsuario().setEmail(email);
		estudiante.getUsuario().setTelefono(ValidacionUnicidadUsuario.normalizarOpcional(dto.getUsuario().getTelefono()));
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
		String numeroControl = ValidacionUnicidadUsuario.normalizarTexto(dto.getNumeroControl());
		String email = ValidacionUnicidadUsuario.normalizarTexto(dto.getUsuario().getEmail());
		if (estudianteRepository.existsByNumeroControlAndUsuarioIdNot(numeroControl, usuarioId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El numero de control ya esta registrado");
		}
		if (usuarioRepository.existsByEmailIgnoreCaseAndUsuarioIdNot(email, usuarioId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El correo electronico ya esta registrado");
		}
		Usuario usuario = estudiante.getUsuario();
		UsuarioRequestDto datosUsuario = dto.getUsuario();
		estudiante.setNumeroControl(numeroControl);
		usuario.setNombre(ValidacionUnicidadUsuario.normalizarTexto(datosUsuario.getNombre()));
		usuario.setApellidos(ValidacionUnicidadUsuario.normalizarTexto(datosUsuario.getApellidos()));
		usuario.setEmail(email);
		usuario.setTelefono(ValidacionUnicidadUsuario.normalizarOpcional(datosUsuario.getTelefono()));
		return EstudianteMapper.mapToEstudianteResponseDto(guardarEstudiante(estudiante));
	}

	@Override
	@Transactional
	public void eliminarEstudiante(Long usuarioId) {
        sesiones.suspenderUsuario(usuarioId);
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
