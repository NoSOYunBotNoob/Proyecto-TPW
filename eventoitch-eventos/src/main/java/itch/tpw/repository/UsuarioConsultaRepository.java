package itch.tpw.repository;
import itch.tpw.client.UsuarioClient;
import org.springframework.stereotype.Repository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;

@Repository @RequiredArgsConstructor
public class UsuarioConsultaRepository {
    private final UsuarioClient usuarios;
    public boolean existeOrganizadorActivo(Long id) {
        // Usuarios centraliza elegibilidad por tipo. P10: identidad del solicitante aun pendiente.
        try {
            var usuario=usuarios.getUsuarioById(id);
            return usuario!=null && id.equals(usuario.getUsuarioId()) && Boolean.TRUE.equals(usuario.getEstatus());
        } catch (feign.FeignException.NotFound ex) {
            return false;
        } catch (feign.FeignException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Usuarios no disponible",ex);
        }
    }
}
