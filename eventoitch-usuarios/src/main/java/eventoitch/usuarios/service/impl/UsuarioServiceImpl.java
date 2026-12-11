package eventoitch.usuarios.service.impl;
import eventoitch.usuarios.security.Identidad;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import eventoitch.usuarios.client.SesionesAutenticacionClient;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import eventoitch.usuarios.dto.request.RegistroUsuarioInternoRequestDto;
import eventoitch.usuarios.dto.request.UsuarioRequestDto;
import eventoitch.usuarios.dto.response.RegistroUsuarioInternoResponseDto;
import eventoitch.usuarios.dto.response.UsuarioResponseDto;
import eventoitch.usuarios.entity.Docente;
import eventoitch.usuarios.entity.Estudiante;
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
			TipoUsuario.ADMINISTRADOR,
            TipoUsuario.GENERAL_INVITADO);

	private final UsuarioRepository usuarioRepository;
    private final SesionesAutenticacionClient sesiones;
	private final FotoUsuarioService fotos;
	private final EstudianteRepository estudianteRepository;
	private final DocenteRepository docenteRepository;

	@Value("${admin.user.email}")
	private String adminEmail;

	@Override
	@Transactional
	public UsuarioResponseDto crearUsuario(UsuarioRequestDto dto) {
		String email = ValidacionUnicidadUsuario.normalizarTexto(dto.getEmail());
		ValidacionUnicidadUsuario.validarEmailDisponible(usuarioRepository, email);
		TipoUsuario tipo = resolverTipoCreacion(dto.getTipoUsuario());
		Usuario usuario = UsuarioMapper.mapToUsuario(dto);
		usuario.setNombre(ValidacionUnicidadUsuario.normalizarTexto(dto.getNombre()));
		usuario.setApellidos(ValidacionUnicidadUsuario.normalizarTexto(dto.getApellidos()));
		usuario.setEmail(email);
		usuario.setTelefono(ValidacionUnicidadUsuario.normalizarOpcional(dto.getTelefono()));
		usuario.setEstatus(true);
		usuario.setTipoUsuario(tipo);
		return UsuarioMapper.mapToUsuarioResponseDto(guardarUsuario(usuario));
	}

	private TipoUsuario resolverTipoCreacion(String tipoSolicitado) {
		String normalizado = ValidacionUnicidadUsuario.normalizarMayusculas(tipoSolicitado);
		if (normalizado == null || "GENERAL_INVITADO".equals(normalizado)) {
			return TipoUsuario.GENERAL_INVITADO;
		}
		if ("ADMINISTRADOR".equals(normalizado)) {
			if (!Identidad.administrador()) {
				throw new ResponseStatusException(HttpStatus.FORBIDDEN,
						"Solo un administrador puede registrar otro administrador");
			}
			return TipoUsuario.ADMINISTRADOR;
		}
		throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
				"Solo se permite crear GENERAL_INVITADO o ADMINISTRADOR en este endpoint");
	}

	@Override
	public void validarDisponibilidadRegistro(RegistroUsuarioInternoRequestDto dto) {
		DatosRegistroPublicoNormalizados datos = validarYNormalizarRegistroPublico(dto);
		validarDisponibilidadRegistroPublico(datos);
	}

	@Override
	@Transactional
	public RegistroUsuarioInternoResponseDto registrarPersonaPublica(RegistroUsuarioInternoRequestDto dto) {
		DatosRegistroPublicoNormalizados datos = validarYNormalizarRegistroPublico(dto);
		validarDisponibilidadRegistroPublico(datos);
		Usuario usuario = new Usuario();
		usuario.setNombre(datos.nombre());
		usuario.setApellidos(datos.apellidos());
		usuario.setEmail(datos.email());
		usuario.setTelefono(datos.telefono());
		usuario.setEstatus(true);
		usuario.setTipoUsuario(datos.tipoUsuario());
		Usuario guardado = guardarUsuario(usuario);
		if (datos.tipoUsuario() == TipoUsuario.ESTUDIANTE) {
			Estudiante estudiante = new Estudiante(null, guardado, datos.numeroControl());
			guardarEstudiantePublico(estudiante);
		} else if (datos.tipoUsuario() == TipoUsuario.DOCENTE) {
			Docente docente = new Docente(null, guardado, datos.rfc());
			guardarDocentePublico(docente);
		}
		return new RegistroUsuarioInternoResponseDto(
				guardado.getUsuarioId(),
				guardado.getNombre(),
				guardado.getApellidos(),
				guardado.getEmail(),
				guardado.getTelefono(),
				guardado.getEstatus(),
				guardado.getTipoUsuario().name(),
				datos.numeroControl(),
				datos.rfc());
	}

	@Override
	@Transactional
	public void revertirRegistroPublico(Long usuarioId) {
		Optional<Usuario> existente = usuarioRepository.buscarParaFoto(usuarioId);
		if (existente.isEmpty()) {
			return;
		}
		Usuario usuario = existente.get();
		if (!Boolean.TRUE.equals(usuario.getEstatus())
				|| usuario.getTipoUsuario() == TipoUsuario.ADMINISTRADOR) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"No se permite revertir este usuario");
		}
		if (estudianteRepository.existsById(usuarioId)) {
			estudianteRepository.deleteById(usuarioId);
			estudianteRepository.flush();
		}
		if (docenteRepository.existsById(usuarioId)) {
			docenteRepository.deleteById(usuarioId);
			docenteRepository.flush();
		}
		usuarioRepository.delete(usuario);
		usuarioRepository.flush();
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
    @Transactional
    public UsuarioResponseDto inicializarAdministradorBase() {
        if (adminEmail == null || adminEmail.isBlank()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Configure ADMIN_USER_EMAIL para inicializar el administrador base");
        }
        Usuario administrador = usuarioRepository.findFirstByEmail(adminEmail)
                .orElseGet(() -> guardarUsuario(new Usuario(null, "Administrador", "Sistema",
                        adminEmail, null, null, true, TipoUsuario.ADMINISTRADOR)));
        if (administrador.getTipoUsuario() != TipoUsuario.ADMINISTRADOR) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El correo del administrador base pertenece a otro tipo de usuario");
        }
        if (!Boolean.TRUE.equals(administrador.getEstatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El administrador base esta inactivo; no se reactiva automaticamente");
        }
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
		Set<Long> aprobados = sesiones.organizadoresAprobados();
        return usuarioRepository.findByTipoUsuarioInAndEstatus(TIPOS_ORGANIZADORES, true)
				.stream()
                .filter(usuario -> aprobados.contains(usuario.getUsuarioId()))
				.map(UsuarioMapper::mapToUsuarioResponseDto)
				.collect(Collectors.toList());
	}

	@Override
	public UsuarioResponseDto buscarOrganizadorActivoPorId(Long usuarioId) {
		Usuario organizador = usuarioRepository.findByUsuarioIdAndEstatus(usuarioId, true)
				.filter(usuario -> TIPOS_ORGANIZADORES.contains(usuario.getTipoUsuario()))
                .filter(usuario -> sesiones.organizadoresAprobados().contains(usuario.getUsuarioId()))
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
        case GENERAL_INVITADO:
        case ESTUDIANTE_ORGANIZADOR:
        case DOCENTE_ORGANIZADOR:
            // Invitado conserva tipo; variantes academicas hacen idempotente el reintento.
            break;
        default:
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Este tipo no requiere promocion de organizador");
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
		String email = ValidacionUnicidadUsuario.normalizarTexto(dto.getEmail());
		if (usuarioRepository.existsByEmailIgnoreCaseAndUsuarioIdNot(email, usuarioId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El correo electronico ya esta registrado");
		}
		usuario.setNombre(ValidacionUnicidadUsuario.normalizarTexto(dto.getNombre()));
		usuario.setApellidos(ValidacionUnicidadUsuario.normalizarTexto(dto.getApellidos()));
		usuario.setEmail(email);
		usuario.setTelefono(ValidacionUnicidadUsuario.normalizarOpcional(dto.getTelefono()));
		return UsuarioMapper.mapToUsuarioResponseDto(guardarUsuario(usuario));
	}

	@Override
	@Transactional
	public void eliminarUsuario(Long usuarioId) {
        sesiones.suspenderUsuario(usuarioId);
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

	private void guardarEstudiantePublico(Estudiante estudiante) {
		try {
			estudianteRepository.saveAndFlush(estudiante);
		} catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El correo o numero de control entra en conflicto con un registro existente", ex);
		}
	}

	private void guardarDocentePublico(Docente docente) {
		try {
			docenteRepository.saveAndFlush(docente);
		} catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El correo o RFC entra en conflicto con un registro existente", ex);
		}
	}

	private DatosRegistroPublicoNormalizados validarYNormalizarRegistroPublico(RegistroUsuarioInternoRequestDto dto) {
		if (dto == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos de registro son obligatorios");
		}
		TipoUsuario tipoUsuario = resolverTipoPublico(dto.getTipoUsuario());
		String nombre = ValidacionUnicidadUsuario.normalizarTexto(dto.getNombre());
		String apellidos = ValidacionUnicidadUsuario.normalizarTexto(dto.getApellidos());
		String email = ValidacionUnicidadUsuario.normalizarTexto(dto.getEmail());
		String telefono = ValidacionUnicidadUsuario.normalizarOpcional(dto.getTelefono());
		String numeroControl = ValidacionUnicidadUsuario.normalizarOpcional(dto.getNumeroControl());
		String rfc = ValidacionUnicidadUsuario.normalizarMayusculas(dto.getRfc());

		if (telefono != null && !telefono.matches("^[0-9]{10}$")) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"El telefono debe contener exactamente 10 digitos");
		}
		if (tipoUsuario == TipoUsuario.ESTUDIANTE) {
			if (numeroControl == null || !numeroControl.matches("^[0-9]{8}$")) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"El numero de control es obligatorio y debe contener exactamente 8 digitos");
			}
			if (rfc != null) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"El RFC solo aplica para el tipo DOCENTE");
			}
		} else if (tipoUsuario == TipoUsuario.DOCENTE) {
			if (rfc == null || !rfc.matches("^[A-Za-z0-9]{13}$")) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"El RFC es obligatorio y debe contener 13 caracteres alfanumericos");
			}
			if (numeroControl != null) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"El numero de control solo aplica para el tipo ESTUDIANTE");
			}
		} else {
			if (numeroControl != null || rfc != null) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"El tipo GENERAL_INVITADO no acepta numero de control ni RFC");
			}
		}
		return new DatosRegistroPublicoNormalizados(tipoUsuario, nombre, apellidos, email, telefono, numeroControl, rfc);
	}

	private void validarDisponibilidadRegistroPublico(DatosRegistroPublicoNormalizados datos) {
		if (datos.tipoUsuario() == TipoUsuario.ESTUDIANTE) {
			ValidacionUnicidadUsuario.validarEstudianteDisponible(
					usuarioRepository, estudianteRepository, datos.email(), datos.numeroControl());
		} else if (datos.tipoUsuario() == TipoUsuario.DOCENTE) {
			ValidacionUnicidadUsuario.validarDocenteDisponible(
					usuarioRepository, docenteRepository, datos.email(), datos.rfc());
		} else {
			ValidacionUnicidadUsuario.validarEmailDisponible(usuarioRepository, datos.email());
		}
	}

	private TipoUsuario resolverTipoPublico(String tipoUsuario) {
		String normalizado = ValidacionUnicidadUsuario.normalizarMayusculas(tipoUsuario);
		if (normalizado == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El tipo de usuario es obligatorio");
		}
		switch (normalizado) {
		case "GENERAL_INVITADO":
			return TipoUsuario.GENERAL_INVITADO;
		case "ESTUDIANTE":
			return TipoUsuario.ESTUDIANTE;
		case "DOCENTE":
			return TipoUsuario.DOCENTE;
		default:
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"El registro publico solo permite los tipos ESTUDIANTE, DOCENTE o GENERAL_INVITADO");
		}
	}

	private record DatosRegistroPublicoNormalizados(
			TipoUsuario tipoUsuario,
			String nombre,
			String apellidos,
			String email,
			String telefono,
			String numeroControl,
			String rfc) {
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


    public boolean puedeAccederPerfil(Long usuarioId) {
        return Identidad.administrador() || Identidad.usuarioId().equals(usuarioId);
    }

}
