package eventoitch.usuarios.service.impl;

import java.util.Locale;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import eventoitch.usuarios.entity.Docente;
import eventoitch.usuarios.entity.Estudiante;
import eventoitch.usuarios.entity.Usuario;
import eventoitch.usuarios.repository.DocenteRepository;
import eventoitch.usuarios.repository.EstudianteRepository;
import eventoitch.usuarios.repository.UsuarioRepository;

final class ValidacionUnicidadUsuario {

	static final String MENSAJE_EMAIL_INACTIVO =
			"Ya tienes una cuenta registrada con este correo electronico, pero esta inactiva. Contacta al administrador para reactivarla.";
	static final String MENSAJE_NUMERO_CONTROL_INACTIVO =
			"Ya tienes una cuenta registrada con este numero de control, pero esta inactiva. Contacta al administrador para reactivarla.";
	static final String MENSAJE_RFC_INACTIVO =
			"Ya tienes una cuenta registrada con este RFC, pero esta inactiva. Contacta al administrador para reactivarla.";

	private ValidacionUnicidadUsuario() {
	}

	static void validarEmailDisponible(UsuarioRepository usuarioRepository, String email) {
		Optional<Usuario> existente = usuarioRepository.findFirstByEmailIgnoreCase(normalizarTexto(email));
		if (existente.isPresent()) {
			if (!Boolean.TRUE.equals(existente.get().getEstatus())) {
				throw new ResponseStatusException(HttpStatus.CONFLICT, MENSAJE_EMAIL_INACTIVO);
			}
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo electronico ya esta registrado");
		}
	}

	static void validarEstudianteDisponible(UsuarioRepository usuarioRepository,
			EstudianteRepository estudianteRepository, String email, String numeroControl) {
		Optional<Usuario> existenteEmail = usuarioRepository.findFirstByEmailIgnoreCase(normalizarTexto(email));
		Optional<Estudiante> existenteEstudiante = estudianteRepository.findByNumeroControl(normalizarTexto(numeroControl));
		if (existenteEmail.isPresent() && !Boolean.TRUE.equals(existenteEmail.get().getEstatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, MENSAJE_EMAIL_INACTIVO);
		}
		if (existenteEstudiante.isPresent() && esInactivo(existenteEstudiante.get().getUsuario())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, MENSAJE_NUMERO_CONTROL_INACTIVO);
		}
		if (existenteEstudiante.isPresent()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El numero de control ya esta registrado");
		}
		if (existenteEmail.isPresent()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo electronico ya esta registrado");
		}
	}

	static void validarDocenteDisponible(UsuarioRepository usuarioRepository,
			DocenteRepository docenteRepository, String email, String rfc) {
		Optional<Usuario> existenteEmail = usuarioRepository.findFirstByEmailIgnoreCase(normalizarTexto(email));
		Optional<Docente> existenteDocente = docenteRepository.findByRfcIgnoreCase(normalizarMayusculas(rfc));
		if (existenteEmail.isPresent() && !Boolean.TRUE.equals(existenteEmail.get().getEstatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, MENSAJE_EMAIL_INACTIVO);
		}
		if (existenteDocente.isPresent() && esInactivo(existenteDocente.get().getUsuario())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, MENSAJE_RFC_INACTIVO);
		}
		if (existenteDocente.isPresent()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El RFC ya esta registrado");
		}
		if (existenteEmail.isPresent()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo electronico ya esta registrado");
		}
	}

	private static boolean esInactivo(Usuario usuario) {
		return usuario == null || !Boolean.TRUE.equals(usuario.getEstatus());
	}

	static String normalizarTexto(String valor) {
		return valor == null ? "" : valor.trim();
	}

	static String normalizarOpcional(String valor) {
		if (valor == null) {
			return null;
		}
		String limpio = valor.trim();
		return limpio.isEmpty() ? null : limpio;
	}

	static String normalizarMayusculas(String valor) {
		String limpio = normalizarOpcional(valor);
		return limpio == null ? null : limpio.toUpperCase(Locale.ROOT);
	}
}
