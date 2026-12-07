package eventoitch.usuarios.service.impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import eventoitch.usuarios.dto.request.DocenteRequestDto;
import eventoitch.usuarios.dto.request.UsuarioRequestDto;
import eventoitch.usuarios.dto.response.DocenteResponseDto;
import eventoitch.usuarios.entity.Docente;
import eventoitch.usuarios.entity.Usuario;
import eventoitch.usuarios.enums.TipoUsuario;
import eventoitch.usuarios.mapper.DocenteMapper;
import eventoitch.usuarios.repository.DocenteRepository;
import eventoitch.usuarios.repository.UsuarioRepository;
import eventoitch.usuarios.service.DocenteService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DocenteServiceImpl implements DocenteService {

	private final DocenteRepository docenteRepository;
	private final UsuarioRepository usuarioRepository;
	private final FotoUsuarioService fotos;

	@Override
	@Transactional
	public DocenteResponseDto crearDocente(DocenteRequestDto dto) {
		if (docenteRepository.existsByRfc(dto.getRfc())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El RFC ya esta registrado");
		}
		if (usuarioRepository.existsByEmail(dto.getUsuario().getEmail())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El correo electronico ya esta registrado");
		}
		Docente docente = DocenteMapper.mapToDocente(dto);
		docente.getUsuario().setEstatus(true);
		docente.getUsuario().setTipoUsuario(TipoUsuario.DOCENTE);
		return DocenteMapper.mapToDocenteResponseDto(guardarDocente(docente));
	}

	@Override
	public List<DocenteResponseDto> listarTodosDocentes() {
		return docenteRepository.findAll().stream()
				.map(DocenteMapper::mapToDocenteResponseDto)
				.collect(Collectors.toList());
	}

	@Override
	public DocenteResponseDto buscarDocentePorId(Long usuarioId) {
		return DocenteMapper.mapToDocenteResponseDto(buscarDocente(usuarioId));
	}

	@Override
	public List<DocenteResponseDto> listarPorEstatus(Boolean estatus) {
		return docenteRepository.findByUsuarioEstatus(estatus).stream()
				.map(DocenteMapper::mapToDocenteResponseDto)
				.collect(Collectors.toList());
	}

	@Override
	@Transactional
	public DocenteResponseDto modificarDocente(Long usuarioId, DocenteRequestDto dto) {
		bloquearUsuario(usuarioId);
		Docente docente = buscarDocente(usuarioId);
		if (docenteRepository.existsByRfcAndUsuarioIdNot(dto.getRfc(), usuarioId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El RFC ya esta registrado");
		}
		if (usuarioRepository.existsByEmailAndUsuarioIdNot(dto.getUsuario().getEmail(), usuarioId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El correo electronico ya esta registrado");
		}
		Usuario usuario = docente.getUsuario();
		UsuarioRequestDto datosUsuario = dto.getUsuario();
		docente.setRfc(dto.getRfc());
		usuario.setNombre(datosUsuario.getNombre());
		usuario.setApellidos(datosUsuario.getApellidos());
		usuario.setEmail(datosUsuario.getEmail());
		usuario.setTelefono(datosUsuario.getTelefono());
		return DocenteMapper.mapToDocenteResponseDto(guardarDocente(docente));
	}

	@Override
	@Transactional
	public void eliminarDocente(Long usuarioId) {
		bloquearUsuario(usuarioId);
		Docente docente = buscarDocente(usuarioId);
		Usuario usuario = docente.getUsuario();
		fotos.eliminar(usuarioId);
		usuario.setEstatus(false);
		usuarioRepository.save(usuario);
	}

	private Docente buscarDocente(Long usuarioId) {
		Docente docente = docenteRepository.findById(usuarioId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"El docente con el id: " + usuarioId + " no existe"));
		TipoUsuario tipo = docente.getUsuario().getTipoUsuario();
		if (tipo != TipoUsuario.DOCENTE && tipo != TipoUsuario.DOCENTE_ORGANIZADOR) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El perfil Docente no corresponde al tipo de usuario");
		}
		return docente;
	}

	private Docente guardarDocente(Docente docente) {
		try {
			Usuario usuario = usuarioRepository.saveAndFlush(docente.getUsuario());
			docente.setUsuario(usuario);
			return docenteRepository.saveAndFlush(docente);
		} catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El correo o RFC entra en conflicto con un registro existente", ex);
		}
	}

    private void bloquearUsuario(Long usuarioId) {
        usuarioRepository.buscarParaFoto(usuarioId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"El usuario no existe"));
    }
}
