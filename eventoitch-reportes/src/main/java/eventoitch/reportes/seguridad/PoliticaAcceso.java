package eventoitch.reportes.seguridad;

import java.util.Set;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;

import jakarta.servlet.http.HttpServletRequest;

public final class PoliticaAcceso {

	private static final Set<String> PERSONAL = Set.of(
			"ROLE_ADMIN", "ROLE_ORGANIZADOR", "ROLE_DOCENTE");

	private PoliticaAcceso() {
	}

	public static boolean permite(Authentication autenticacion,
			HttpServletRequest request) {
		if (autenticacion == null || !autenticacion.isAuthenticated()
				|| !"GET".equals(request.getMethod())) {
			return false;
		}
		Set<String> autoridades = autenticacion.getAuthorities().stream()
				.map(autoridad -> autoridad.getAuthority())
				.collect(java.util.stream.Collectors.toSet());
		if (autoridades.stream().anyMatch(PERSONAL::contains)) {
			return true;
		}
		if (!autoridades.contains("ROLE_ESTUDIANTE")
				|| !(autenticacion.getPrincipal() instanceof Jwt jwt)
				|| !(jwt.getClaim("usuarioId") instanceof Number numero)) {
			return false;
		}
		String ruta = request.getRequestURI().substring(request.getContextPath().length());
		java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(
				"/api/reportes/estudiantes/([0-9]+)/participacion(?:/pdf)?").matcher(ruta);
		return matcher.matches() && numero.longValue() == Long.parseLong(matcher.group(1));
	}
}
