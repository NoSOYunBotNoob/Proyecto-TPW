package eventoitch.autenticacion.security;

import java.io.IOException;
import java.util.function.Consumer;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.TransactionException;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;

/** Una confirmacion de sesion despues del bearer; los JWT internos no consultan Autenticacion. */
public class ValidacionSesionFilter extends OncePerRequestFilter {
    private final Consumer<Jwt> comprobarSesion;

    public ValidacionSesionFilter(Consumer<Jwt> comprobarSesion) {
        this.comprobarSesion = comprobarSesion;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        return "/api/autenticaciones/login".equals(ruta)
                || "/actuator/health".equals(ruta) || ruta.startsWith("/actuator/health/")
                || org.springframework.web.cors.CorsUtils.isPreFlightRequest(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.isAuthenticated()
                && autenticacion.getPrincipal() instanceof Jwt token
                && "user".equals(token.getClaimAsString("token_use"))) {
            try {
                comprobarSesion.accept(token);
            } catch (ResponseStatusException ex) {
                SecurityContextHolder.clearContext();
                if (ex.getStatusCode().value() == 401) {
                    response.setHeader("WWW-Authenticate", "Bearer error=\"invalid_token\"");
                }
                response.sendError(ex.getStatusCode().value(), ex.getReason());
                return;
            } catch (DataAccessException | TransactionException ex) {
                SecurityContextHolder.clearContext();
                response.sendError(503, "No fue posible comprobar la sesion en Autenticacion");
                return;
            }
        }
        // No capturar aqui errores de la operacion de negocio posterior.
        chain.doFilter(request, response);
    }
}
