package eventoitch.autenticacion.service.impl;

import java.time.LocalDateTime;
import java.time.Duration;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatusCode;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import eventoitch.autenticacion.client.UsuarioClient;
import eventoitch.autenticacion.dto.request.AutenticacionRequestDto;
import eventoitch.autenticacion.dto.request.CredencialesRequestDto;
import eventoitch.autenticacion.dto.request.LoginRequestDto;
import eventoitch.autenticacion.dto.request.RegistroPublicoRequestDto;
import eventoitch.autenticacion.dto.request.RegistroUsuarioInternoRequestDto;
import eventoitch.autenticacion.dto.response.AutenticacionResponseDto;
import eventoitch.autenticacion.dto.response.RegistroPublicoResponseDto;
import eventoitch.autenticacion.dto.response.RegistroUsuarioInternoResponseDto;
import eventoitch.autenticacion.dto.response.UsuarioResponseDto;
import eventoitch.autenticacion.dto.response.LoginResponseDto;
import eventoitch.autenticacion.dto.response.SesionValidadaResponseDto;
import tools.jackson.databind.json.JsonMapper;
import eventoitch.autenticacion.entity.Autenticacion;
import eventoitch.autenticacion.entity.AutenticacionRol;
import eventoitch.autenticacion.entity.AutenticacionRolId;
import eventoitch.autenticacion.entity.EstadoSolicitudOrganizador;
import eventoitch.autenticacion.entity.Rol;
import eventoitch.autenticacion.entity.SesionUsuario;
import eventoitch.autenticacion.mapper.AutenticacionMapper;
import eventoitch.autenticacion.repository.AutenticacionRepository;
import eventoitch.autenticacion.repository.RolRepository;
import eventoitch.autenticacion.repository.SesionUsuarioRepository;
import eventoitch.autenticacion.security.Identidad;
import eventoitch.autenticacion.security.JwtUsuarios;
import eventoitch.autenticacion.service.ReglasRolesUsuario;
import eventoitch.autenticacion.service.AutenticacionService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AutenticacionServiceImpl implements AutenticacionService {
	private final AutenticacionRepository autenticacionRepository;
	private final RolRepository rolRepository;
	private final UsuarioClient usuarioClient;
	private final PasswordEncoder passwordEncoder;
	private final JwtUsuarios jwt;
	private final SesionUsuarioRepository sesionesRepository;

    @Override
    @Transactional
    public void inicializarAdministrador(String username, String password) {
        if (username == null || username.isBlank() || username.length() > 100
                || password == null || password.isBlank() || password.length() < 12 || password.length() > 72
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Configure AUTH_ADMIN_USERNAME (hasta 100 caracteres) y AUTH_ADMIN_PASSWORD (12 a 72 caracteres, hasta 72 bytes UTF-8)");
        }
        UsuarioResponseDto administrador;
        try {
            administrador = usuarioClient.inicializarAdministradorBase();
        } catch (FeignException ex) {
            throw new IllegalStateException("No se pudo asegurar el administrador en Usuarios: revise disponibilidad en Eureka, ADMIN_USER_EMAIL y estado/tipo de la persona", ex);
        }
        if (administrador == null || administrador.getUsuarioId() == null
                || !Boolean.TRUE.equals(administrador.getEstatus())
                || !"ADMINISTRADOR".equals(administrador.getTipoUsuario())) {
            throw new IllegalStateException("Usuarios debe confirmar un administrador base activo");
        }
        Optional<Autenticacion> porNombre = autenticacionRepository.findByUsername(username);
        Optional<Autenticacion> porUsuario = autenticacionRepository.findByUsuarioId(administrador.getUsuarioId());
        Autenticacion cuenta;
        if (porNombre.isPresent() || porUsuario.isPresent()) {
            if (porNombre.isEmpty() || porUsuario.isEmpty()
                    || !porNombre.get().getId().equals(porUsuario.get().getId())) {
                throw new IllegalStateException("El username y administrador base no corresponden a la misma cuenta; no se reasignan credenciales");
            }
            cuenta = porUsuario.get();
            if (!Boolean.TRUE.equals(cuenta.getAprobada())) {
                throw new IllegalStateException("La cuenta administrativa esta desaprobada; no se reactiva automaticamente");
            }
            if (cuenta.getPasswordHash() == null
                    || !cuenta.getPasswordHash().matches("\\$2[aby]\\$[0-9]{2}\\$[./A-Za-z0-9]{53}")) {
                throw new IllegalStateException("La cuenta administrativa no tiene un hash BCrypt valido; no se reemplaza su contrasena automaticamente");
            }
        } else {
            AutenticacionRequestDto dto = new AutenticacionRequestDto();
            dto.setUsuarioId(administrador.getUsuarioId());
            dto.setUsername(username);
            dto.setPassword(password);
            crearAutenticacion(dto);
            cuenta = porUsuario(administrador.getUsuarioId());
            cuenta.setAprobada(true);
        }
        // Se verifica tambien en reinicios, sin cambiar contrasena ni identidad existentes.
        List<String> roles = sincronizarRoles(cuenta, administrador.getTipoUsuario());
        if (!roles.contains("ROLE_ADMINISTRADOR") || !roles.contains("ROLE_USUARIO")) {
            throw new IllegalStateException("La cuenta inicial debe conservar USUARIO y ADMINISTRADOR");
        }
        autenticacionRepository.flush();
    }

	@Override
	@Transactional
	public RegistroPublicoResponseDto registrarPublico(RegistroPublicoRequestDto dto) {
		DatosRegistroPublico datos = validarYNormalizarRegistroPublico(dto);
		if (rolRepository.findByNombre("ROLE_USUARIO")
				.filter(rol -> Boolean.TRUE.equals(rol.getActivo()))
				.isEmpty()) {
			throw error(HttpStatus.SERVICE_UNAVAILABLE, "El rol inicial de usuario no esta disponible");
		}
		RegistroUsuarioInternoRequestDto solicitudUsuario = new RegistroUsuarioInternoRequestDto(
				datos.tipoUsuario(),
				datos.nombre(),
				datos.apellidos(),
				datos.email(),
				datos.telefono(),
				datos.numeroControl(),
				datos.rfc());
		if (Boolean.TRUE.equals(autenticacionRepository.existsByUsername(datos.username()))) {
			validarDisponibilidadEnUsuarios(solicitudUsuario);
			throw error(HttpStatus.CONFLICT, "El nombre de usuario ya esta registrado");
		}
		RegistroUsuarioInternoResponseDto persona = registrarEnUsuarios(solicitudUsuario);
		if (persona == null || persona.getUsuarioId() == null
				|| !Boolean.TRUE.equals(persona.getEstatus())
				|| !datos.tipoUsuario().equals(persona.getTipoUsuario())) {
			if (persona != null && persona.getUsuarioId() != null) {
				compensarRegistroEnUsuarios(persona.getUsuarioId());
			}
			throw error(HttpStatus.BAD_GATEWAY, "Respuesta de Usuarios incompatible al registrar la persona");
		}
		try {
			if (Boolean.TRUE.equals(autenticacionRepository.existsByUsuarioId(persona.getUsuarioId()))
					|| Boolean.TRUE.equals(autenticacionRepository.existsByUsername(datos.username()))) {
				throw error(HttpStatus.CONFLICT, "El nombre de usuario ya esta registrado");
			}
			Autenticacion cuenta = new Autenticacion();
			cuenta.setUsuarioId(persona.getUsuarioId());
			cuenta.setUsername(datos.username());
			cuenta.setPasswordHash(passwordEncoder.encode(datos.password()));
			cuenta.setAprobada(false);
			cuenta.setSolicitudOrganizador(datos.solicitaOrganizador()
					? EstadoSolicitudOrganizador.PENDIENTE : EstadoSolicitudOrganizador.SIN_SOLICITUD);
			cuenta.setAutenticacionRoles(new ArrayList<>());
			cuenta = autenticacionRepository.saveAndFlush(cuenta);
			List<String> roles = sincronizarRoles(cuenta, persona.getTipoUsuario());
			String mensaje = datos.solicitaOrganizador()
					? "Registro completado. Tu cuenta esta pendiente de aprobacion y tu solicitud para organizar se revisara por separado."
					: "Registro completado. Tu cuenta esta pendiente de aprobacion por un administrador.";
			return new RegistroPublicoResponseDto(
					cuenta.getId(),
					persona.getUsuarioId(),
					cuenta.getUsername(),
					persona.getNombre(),
					persona.getApellidos(),
					persona.getEmail(),
					persona.getTelefono(),
					persona.getTipoUsuario(),
					persona.getNumeroControl(),
					persona.getRfc(),
					cuenta.getAprobada(),
					cuenta.getSolicitudOrganizador(),
					roles,
					mensaje);
		} catch (DataIntegrityViolationException ex) {
			compensarRegistroEnUsuarios(persona.getUsuarioId());
			throw error(HttpStatus.CONFLICT, "El nombre de usuario ya esta registrado");
		} catch (RuntimeException ex) {
			compensarRegistroEnUsuarios(persona.getUsuarioId());
			throw ex;
		}
	}

	@Override
	@Transactional
	public AutenticacionResponseDto crearAutenticacion(AutenticacionRequestDto dto) {
		UsuarioResponseDto usuario = buscarUsuarioActivo(dto.getUsuarioId());
		if (autenticacionRepository.existsByUsuarioId(dto.getUsuarioId())
				|| autenticacionRepository.existsByUsername(dto.getUsername()))
			throw error(HttpStatus.CONFLICT, "El usuario o username ya tiene credenciales");
		Autenticacion cuenta = new Autenticacion();
		cuenta.setUsuarioId(dto.getUsuarioId());
		cuenta.setUsername(dto.getUsername());
		cuenta.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
		cuenta.setAprobada(Identidad.administrador());
        cuenta.setSolicitudOrganizador(Boolean.TRUE.equals(dto.getSolicitaOrganizador())
            ? EstadoSolicitudOrganizador.PENDIENTE : EstadoSolicitudOrganizador.SIN_SOLICITUD);
		cuenta.setAutenticacionRoles(new ArrayList<>());
		cuenta = autenticacionRepository.save(cuenta);
		sincronizarRoles(cuenta, usuario.getTipoUsuario());
		return respuesta(cuenta);
	}

	@Override
	@Transactional(readOnly = true)
	public List<AutenticacionResponseDto> listarTodasAutenticaciones() {
		return autenticacionRepository.findAll().stream().map(this::respuesta).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public AutenticacionResponseDto buscarAutenticacionPorId(Long id) {
		return respuesta(buscar(id));
	}

	@Transactional(readOnly = true)
	public AutenticacionResponseDto buscarMiAutenticacion(Long usuarioId) {
		return respuesta(porUsuario(usuarioId));
	}

	@Override
	@Transactional
	public AutenticacionResponseDto modificarAutenticacion(Long id, AutenticacionRequestDto dto) {
		Autenticacion cuenta = buscar(id);
		if (!cuenta.getUsuarioId().equals(dto.getUsuarioId()))
			throw error(HttpStatus.BAD_REQUEST, "No se puede reasignar una cuenta a otra persona");
		cambiarCredenciales(cuenta, dto.getUsername(), dto.getPassword());
		return respuesta(cuenta);
	}

	@Transactional
	public AutenticacionResponseDto modificarMiAutenticacion(Long usuarioId, CredencialesRequestDto dto) {
		Autenticacion cuenta = porUsuario(usuarioId);
		if (!passwordEncoder.matches(dto.getPasswordActual(), cuenta.getPasswordHash()))
			throw error(HttpStatus.UNAUTHORIZED, "Credenciales incorrectas");
		cambiarCredenciales(cuenta, dto.getUsername(), dto.getPasswordNueva());
		return respuesta(cuenta);
	}

	private void cambiarCredenciales(Autenticacion cuenta, String username, String password) {
		if (!cuenta.getUsername().equals(username) && autenticacionRepository.existsByUsername(username))
			throw error(HttpStatus.CONFLICT, "El username ya existe");
		sesionesRepository.revocarPorUsuario(cuenta.getUsuarioId());
		cuenta.setUsername(username);
		if (password != null && !password.isBlank())
			cuenta.setPasswordHash(passwordEncoder.encode(password));
		autenticacionRepository.save(cuenta);
	}

	@Override
	@Transactional
	public void eliminarAutenticacion(Long id) {
		Autenticacion cuenta = buscar(id);
		sesionesRepository.revocarPorUsuario(cuenta.getUsuarioId());
		autenticacionRepository.delete(cuenta);
	}

	@Transactional
	public LoginResponseDto iniciarSesion(LoginRequestDto dto) {
		Autenticacion cuenta = autenticacionRepository.findByUsername(dto.getUsername())
				.orElseThrow(() -> error(HttpStatus.UNAUTHORIZED, "Credenciales incorrectas"));
		if (!passwordEncoder.matches(dto.getPassword(), cuenta.getPasswordHash()))
			throw error(HttpStatus.UNAUTHORIZED, "Credenciales incorrectas");
		UsuarioResponseDto usuario = buscarUsuarioActivo(cuenta.getUsuarioId());
		List<String> roles = sincronizarRoles(cuenta, usuario.getTipoUsuario());
		Jwt token = jwt.emitir(cuenta.getUsername(), cuenta.getUsuarioId(), usuario.getTipoUsuario(),
				Boolean.TRUE.equals(cuenta.getAprobada()),
                cuenta.getSolicitudOrganizador() == EstadoSolicitudOrganizador.APROBADA, roles);
		SesionUsuario sesion = new SesionUsuario();
        sesion.setJti(token.getId());
        sesion.setUsuarioId(cuenta.getUsuarioId());
        sesion.setExpiraEn(token.getExpiresAt());
        sesion.setRevocada(false);
        sesionesRepository.save(sesion);
        cuenta.setUltimoAcceso(LocalDateTime.ofInstant(token.getIssuedAt(), jwt.zona()));
		autenticacionRepository.save(cuenta);
		Duration duracion = Duration.between(token.getIssuedAt(), token.getExpiresAt());
		String legible = duracion.toHours() + " h " + duracion.toMinutesPart() + " min " + duracion.toSecondsPart()
				+ " s";
		return new LoginResponseDto(token.getTokenValue(), "Bearer", token.getIssuedAt().atZone(jwt.zona()),
				token.getExpiresAt().atZone(jwt.zona()), legible, duracion.toSeconds(), jwt.zona().getId(),
				cuenta.getUsuarioId(), usuario.getTipoUsuario(), Boolean.TRUE.equals(cuenta.getAprobada()), roles);
	}

	@Transactional
	public AutenticacionResponseDto aprobar(Long id, boolean aprobada) {
		Autenticacion cuenta = buscar(id);
		UsuarioResponseDto usuario = buscarUsuarioActivo(cuenta.getUsuarioId());
		sesionesRepository.revocarPorUsuario(cuenta.getUsuarioId());
		cuenta.setAprobada(aprobada);
		sincronizarRoles(cuenta, usuario.getTipoUsuario());
		return respuesta(cuenta);
	}

    @Override
    @Transactional
    public AutenticacionResponseDto solicitarOrganizador(Long usuarioId) {
        Autenticacion cuenta = porUsuario(usuarioId);
        UsuarioResponseDto usuario = buscarUsuarioActivo(usuarioId);
        if ("ADMINISTRADOR".equals(usuario.getTipoUsuario())) {
            throw error(HttpStatus.BAD_REQUEST, "El administrador ya puede organizar");
        }
        if (cuenta.getSolicitudOrganizador() == EstadoSolicitudOrganizador.APROBADA
                || cuenta.getSolicitudOrganizador() == EstadoSolicitudOrganizador.PENDIENTE) {
            return respuesta(cuenta);
        }
        cuenta.setSolicitudOrganizador(EstadoSolicitudOrganizador.PENDIENTE);
        return respuesta(cuenta);
    }

    @Override
    @Transactional
    public AutenticacionResponseDto resolverSolicitudOrganizador(Long id, boolean aprobada) {
        Autenticacion cuenta = buscar(id);
        UsuarioResponseDto usuario = buscarUsuarioActivo(cuenta.getUsuarioId());
        if ("ADMINISTRADOR".equals(usuario.getTipoUsuario())) {
            throw error(HttpStatus.BAD_REQUEST, "El administrador no necesita solicitud de organizador");
        }
        if (cuenta.getSolicitudOrganizador() == EstadoSolicitudOrganizador.APROBADA && aprobada) {
            return respuesta(cuenta);
        }
        if (cuenta.getSolicitudOrganizador() != EstadoSolicitudOrganizador.PENDIENTE) {
            throw error(HttpStatus.CONFLICT, "No hay una solicitud pendiente; no se permiten descensos");
        }
        if (aprobada && !Boolean.TRUE.equals(cuenta.getAprobada())) {
            throw error(HttpStatus.CONFLICT, "Primero debe aprobar la cuenta");
        }
        if (!aprobada && List.of("ESTUDIANTE_ORGANIZADOR", "DOCENTE_ORGANIZADOR").contains(usuario.getTipoUsuario())) {
            throw error(HttpStatus.CONFLICT, "La promocion academica ya se aplico; reintente confirmar la aprobacion");
        }
        sesionesRepository.revocarPorUsuario(cuenta.getUsuarioId());
        if (aprobada) {
            try {
                usuario = usuarioClient.convertirEnOrganizador(cuenta.getUsuarioId());
            } catch (FeignException ex) {
                if (ex.status() == 400 || ex.status() == 409 || ex.status() == 422) {
                    throw error(HttpStatus.CONFLICT, "Usuarios rechazo la promocion; revise el tipo y perfil academico");
                }
                throw error(HttpStatus.SERVICE_UNAVAILABLE, "No fue posible confirmar la promocion en Usuarios; puede reintentar");
            }
            if (usuario == null || !cuenta.getUsuarioId().equals(usuario.getUsuarioId())
                    || !Boolean.TRUE.equals(usuario.getEstatus())
                    || !List.of("ESTUDIANTE_ORGANIZADOR", "DOCENTE_ORGANIZADOR", "GENERAL_INVITADO")
                        .contains(usuario.getTipoUsuario())) {
                throw error(HttpStatus.BAD_GATEWAY, "Usuarios no confirmo una promocion compatible");
            }
        }
        cuenta.setSolicitudOrganizador(aprobada
            ? EstadoSolicitudOrganizador.APROBADA : EstadoSolicitudOrganizador.RECHAZADA);
        sincronizarRoles(cuenta, usuario.getTipoUsuario());
        return respuesta(cuenta);
    }

    private List<String> sincronizarRoles(Autenticacion cuenta, String tipo) {
        List<String> esperados = ReglasRolesUsuario.paraTipo(tipo, Boolean.TRUE.equals(cuenta.getAprobada()),
                cuenta.getSolicitudOrganizador() == EstadoSolicitudOrganizador.APROBADA);
        List<Rol> catalogo = esperados.stream()
                .map(nombre -> rolRepository.findByNombre(nombre)
                        .filter(rol -> Boolean.TRUE.equals(rol.getActivo()))
                        .orElseThrow(() -> error(HttpStatus.FORBIDDEN, "La cuenta requiere un rol activo no disponible")))
                .toList();
        List<AutenticacionRol> enlaces = cuenta.getAutenticacionRoles();
        List<AutenticacionRol> obsoletos = enlaces.stream()
                .filter(enlace -> !esperados.contains(enlace.getRol().getNombre()))
                .toList();
        List<Rol> faltantes = catalogo.stream()
                .filter(rol -> enlaces.stream().noneMatch(enlace -> enlace.getRol().getId().equals(rol.getId())))
                .toList();
        if (obsoletos.isEmpty() && faltantes.isEmpty()) {
            return esperados;
        }
        sesionesRepository.revocarPorUsuario(cuenta.getUsuarioId());
        // Una sola via de escritura: la cuenta administra sus enlaces mediante cascada y orphanRemoval.
        // No mezclar save/merge del hijo con otra instancia del mismo ID dentro de esta coleccion.
        enlaces.removeAll(obsoletos);
        for (Rol rol : faltantes) {
            AutenticacionRol enlace = new AutenticacionRol(
                    new AutenticacionRolId(cuenta.getId(), rol.getId()), cuenta, rol);
            enlaces.add(enlace);
        }
        autenticacionRepository.flush();
        return esperados;
    }

    @Override
    @Transactional(readOnly = true)
    public SesionValidadaResponseDto validarSesion(String token) {
        Jwt validado;
        try {
            validado = jwt.validar(token);
        } catch (JwtException ex) {
            throw error(HttpStatus.UNAUTHORIZED, "JWT de usuario invalido o expirado");
        }
        Long usuarioId = ((Number) validado.getClaim("usuarioId")).longValue();
        SesionUsuario sesion = sesionesRepository.findById(validado.getId())
                .orElseThrow(() -> error(HttpStatus.UNAUTHORIZED, "Sesion inexistente"));
        if (sesion.isRevocada() || !usuarioId.equals(sesion.getUsuarioId())
                || !sesion.getExpiraEn().isAfter(Instant.now())) {
            throw error(HttpStatus.UNAUTHORIZED, "Sesion revocada o expirada");
        }
        Autenticacion cuenta = autenticacionRepository.findByUsuarioId(usuarioId)
                .orElseThrow(() -> error(HttpStatus.UNAUTHORIZED, "Cuenta inexistente"));
        boolean aprobada = Boolean.TRUE.equals(cuenta.getAprobada());
        boolean organizadorAprobado = cuenta.getSolicitudOrganizador() == EstadoSolicitudOrganizador.APROBADA;
        List<String> rolesToken = validado.getClaimAsStringList("roles");
        Set<String> rolesActuales = cuenta.getAutenticacionRoles().stream()
                .map(AutenticacionRol::getRol)
                .filter(rol -> Boolean.TRUE.equals(rol.getActivo()))
                .map(Rol::getNombre)
                .collect(Collectors.toSet());
        Set<String> compatibles = new HashSet<>(ReglasRolesUsuario.paraTipo(
                validado.getClaimAsString("tipoUsuario"), aprobada, organizadorAprobado));
        if (!cuenta.getUsername().equals(validado.getSubject())
                || aprobada != Boolean.TRUE.equals(validado.getClaimAsBoolean("aprobada"))
                || organizadorAprobado != Boolean.TRUE.equals(validado.getClaimAsBoolean("organizadorAprobado"))
                || !rolesActuales.equals(new HashSet<>(rolesToken))
                || !rolesActuales.equals(compatibles)) {
            throw error(HttpStatus.UNAUTHORIZED, "La cuenta o sus permisos cambiaron; inicie sesion otra vez");
        }
        return new SesionValidadaResponseDto(validado.getId(), usuarioId, cuenta.getUsername(),
                aprobada, organizadorAprobado, rolesToken, validado.getExpiresAt());
    }

    @Override
    @Transactional
    public void cerrarSesion(String jti, Long usuarioId) {
        sesionesRepository.revocarSesion(jti, usuarioId);
    }

    @Override
    @Transactional
    public void suspenderUsuario(Long usuarioId) {
        Optional<Autenticacion> existente = autenticacionRepository.findByUsuarioId(usuarioId);
        if (existente.isPresent()) {
            existente.get().setAprobada(false);
            // Version optimista evita que una escritura concurrente restaure la aprobacion.
            autenticacionRepository.flush();
        }
        sesionesRepository.revocarPorUsuario(usuarioId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> listarOrganizadoresAprobados() {
        return autenticacionRepository.buscarOrganizadoresAprobados();
    }

    @Override
    @Transactional(readOnly = true)
    public eventoitch.autenticacion.dto.response.EstadoCuentaInternaDto estadoCuentaInterna(Long usuarioId) {
        Autenticacion cuenta = porUsuario(usuarioId);
        List<String> roles = cuenta.getAutenticacionRoles().stream().map(AutenticacionRol::getRol)
                .filter(rol -> Boolean.TRUE.equals(rol.getActivo())).map(Rol::getNombre).distinct().sorted().toList();
        return new eventoitch.autenticacion.dto.response.EstadoCuentaInternaDto(
                usuarioId, Boolean.TRUE.equals(cuenta.getAprobada()), roles);
    }

	private Autenticacion buscar(Long id) {
		return autenticacionRepository.findById(id)
				.orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Cuenta inexistente"));
	}

	private Autenticacion porUsuario(Long id) {
		return autenticacionRepository.findByUsuarioId(id)
				.orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Cuenta inexistente"));
	}

	private AutenticacionResponseDto respuesta(Autenticacion cuenta) {
		AutenticacionResponseDto dto = AutenticacionMapper.mapToAutenticacionResponseDto(cuenta);
		dto.setAprobada(cuenta.getAprobada());
        dto.setSolicitudOrganizador(cuenta.getSolicitudOrganizador());
		return dto;
	}

	private UsuarioResponseDto buscarUsuarioActivo(Long id) {
		try {
			UsuarioResponseDto usuario = usuarioClient.buscarUsuarioPorId(id);
			if (usuario == null || !id.equals(usuario.getUsuarioId()))
				throw error(HttpStatus.BAD_GATEWAY, "Respuesta de Usuarios incompatible");
			if (!Boolean.TRUE.equals(usuario.getEstatus()))
				throw error(HttpStatus.FORBIDDEN, "Usuario inactivo");
			return usuario;
		} catch (FeignException.NotFound ex) {
			throw error(HttpStatus.NOT_FOUND, "Usuario inexistente");
		} catch (FeignException ex) {
			throw error(HttpStatus.SERVICE_UNAVAILABLE, "Usuarios no disponible");
		}
	}

	private static ResponseStatusException error(HttpStatus status, String mensaje) {
		return new ResponseStatusException(status, mensaje);
	}

	private DatosRegistroPublico validarYNormalizarRegistroPublico(RegistroPublicoRequestDto dto) {
		if (dto == null) {
			throw error(HttpStatus.BAD_REQUEST, "Los datos de registro son obligatorios");
		}
		String tipoUsuario = normalizarMayusculas(dto.getTipoUsuario());
		if (tipoUsuario == null || !List.of("GENERAL_INVITADO", "ESTUDIANTE", "DOCENTE").contains(tipoUsuario)) {
			throw error(HttpStatus.BAD_REQUEST,
					"El registro publico solo permite los tipos ESTUDIANTE, DOCENTE o GENERAL_INVITADO");
		}
		String nombre = normalizarObligatorio(dto.getNombre(), "El nombre es obligatorio");
		String apellidos = normalizarObligatorio(dto.getApellidos(), "Los apellidos son obligatorios");
		String email = normalizarObligatorio(dto.getEmail(), "El correo electronico es obligatorio");
		String telefono = normalizarOpcional(dto.getTelefono());
		String numeroControl = normalizarOpcional(dto.getNumeroControl());
		String rfc = normalizarMayusculas(dto.getRfc());
		String username = normalizarObligatorio(dto.getUsername(), "El username es obligatorio");
		String password = dto.getPassword();
		if (password == null || password.isBlank() || password.length() < 8 || password.length() > 72) {
			throw error(HttpStatus.BAD_REQUEST, "La contrasena debe contener entre 8 y 72 caracteres");
		}
		if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw error(HttpStatus.BAD_REQUEST, "La contrasena no puede exceder 72 bytes UTF-8");
		}
		if (telefono != null && !telefono.matches("^[0-9]{10}$")) {
			throw error(HttpStatus.BAD_REQUEST, "El telefono debe contener exactamente 10 digitos");
		}
		if ("ESTUDIANTE".equals(tipoUsuario)) {
			if (numeroControl == null || !numeroControl.matches("^[0-9]{8}$")) {
				throw error(HttpStatus.BAD_REQUEST,
						"El numero de control es obligatorio y debe contener exactamente 8 digitos");
			}
			if (rfc != null) {
				throw error(HttpStatus.BAD_REQUEST, "El RFC solo aplica para el tipo DOCENTE");
			}
		} else if ("DOCENTE".equals(tipoUsuario)) {
			if (rfc == null || !rfc.matches("^[A-Za-z0-9]{13}$")) {
				throw error(HttpStatus.BAD_REQUEST,
						"El RFC es obligatorio y debe contener 13 caracteres alfanumericos");
			}
			if (numeroControl != null) {
				throw error(HttpStatus.BAD_REQUEST, "El numero de control solo aplica para el tipo ESTUDIANTE");
			}
		} else if (numeroControl != null || rfc != null) {
			throw error(HttpStatus.BAD_REQUEST,
					"El tipo GENERAL_INVITADO no acepta numero de control ni RFC");
		}
		return new DatosRegistroPublico(
				tipoUsuario,
				nombre,
				apellidos,
				email,
				telefono,
				numeroControl,
				rfc,
				username,
				password,
				Boolean.TRUE.equals(dto.getSolicitaOrganizador()));
	}

	private void validarDisponibilidadEnUsuarios(RegistroUsuarioInternoRequestDto solicitud) {
		try {
			usuarioClient.validarDisponibilidadRegistro(solicitud);
		} catch (FeignException ex) {
			throw traducirErrorRegistroUsuarios(ex);
		}
	}

	private RegistroUsuarioInternoResponseDto registrarEnUsuarios(RegistroUsuarioInternoRequestDto solicitud) {
		try {
			return usuarioClient.registrarUsuarioInterno(solicitud);
		} catch (FeignException ex) {
			throw traducirErrorRegistroUsuarios(ex);
		}
	}

	private void compensarRegistroEnUsuarios(Long usuarioId) {
		try {
			usuarioClient.revertirRegistroInterno(usuarioId);
		} catch (RuntimeException ignorada) {
			// Conservar el error original de Autenticacion si la compensacion remota falla.
		}
	}

	private ResponseStatusException traducirErrorRegistroUsuarios(FeignException ex) {
		int status = ex.status();
		if (status == 400 || status == 409 || status == 422) {
			String mensaje = extraerMensajeRemoto(ex,
					status == 409
							? "Los datos entran en conflicto con un registro existente"
							: "Los datos de la persona no son validos");
			return new ResponseStatusException(HttpStatusCode.valueOf(status), mensaje);
		}
		return error(HttpStatus.SERVICE_UNAVAILABLE, "Usuarios no disponible; no se pudo completar el registro");
	}

	private String extraerMensajeRemoto(FeignException ex, String predeterminado) {
		String texto = ex.contentUTF8();
		if (texto == null || texto.isBlank()) {
			return predeterminado;
		}
		try {
			JsonMapper json = JsonMapper.builder().build();
			Map<?, ?> cuerpo = json.readValue(texto, Map.class);
			for (String clave : List.of("message", "detail", "mensaje")) {
				Object valor = cuerpo.get(clave);
				if (valor instanceof String mensaje && !mensaje.isBlank()) {
					return mensaje.trim();
				}
			}
		} catch (RuntimeException ignorada) {
			// No exponer cuerpos arbitrarios si el servicio devolvio otro formato.
		}
		return predeterminado;
	}

	private static String normalizarObligatorio(String valor, String mensaje) {
		String limpio = normalizarOpcional(valor);
		if (limpio == null) {
			throw error(HttpStatus.BAD_REQUEST, mensaje);
		}
		return limpio;
	}

	private static String normalizarOpcional(String valor) {
		if (valor == null) {
			return null;
		}
		String limpio = valor.trim();
		return limpio.isEmpty() ? null : limpio;
	}

	private static String normalizarMayusculas(String valor) {
		String limpio = normalizarOpcional(valor);
		return limpio == null ? null : limpio.toUpperCase(Locale.ROOT);
	}

	private record DatosRegistroPublico(
			String tipoUsuario,
			String nombre,
			String apellidos,
			String email,
			String telefono,
			String numeroControl,
			String rfc,
			String username,
			String password,
			boolean solicitaOrganizador) {
	}
}
