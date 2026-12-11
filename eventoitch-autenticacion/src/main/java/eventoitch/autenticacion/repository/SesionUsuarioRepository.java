package eventoitch.autenticacion.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import eventoitch.autenticacion.entity.SesionUsuario;

public interface SesionUsuarioRepository extends JpaRepository<SesionUsuario, String> {
    @Modifying(flushAutomatically = true)
    @Query("update SesionUsuario s set s.revocada = true where s.usuarioId = :usuarioId and s.revocada = false")
    int revocarPorUsuario(@Param("usuarioId") Long usuarioId);

    @Modifying(flushAutomatically = true)
    @Query("update SesionUsuario s set s.revocada = true where s.jti = :jti and s.usuarioId = :usuarioId")
    int revocarSesion(@Param("jti") String jti, @Param("usuarioId") Long usuarioId);

    @Modifying(flushAutomatically = true)
    @Query("update SesionUsuario s set s.revocada = true where s.revocada = false")
    int revocarTodas();
}
