package com.eventoitch.notificaciones.security;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.TimeZone;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Estado compartido de revocacion; no consulta al proceso HTTP de Autenticacion. */
@Component
public class SesionesUsuario {
    private final String url;
    private final String username;
    private final String password;
    public SesionesUsuario(@Value("${seguridad.usuarios.sesiones.url}") String url,
            @Value("${seguridad.usuarios.sesiones.username}") String username,
            @Value("${seguridad.usuarios.sesiones.password}") String password) {
        this.url=url; this.username=username; this.password=password;
    }
    private static Calendar utc() { return Calendar.getInstance(TimeZone.getTimeZone("UTC")); }
    public boolean vigente(String jti, Long usuarioId, Instant now, boolean aprobada,List<String> roles) {
        try (var c=DriverManager.getConnection(url,username,password);
             var q=c.prepareStatement("SELECT s.expira_en, s.revocada, a.aprobada FROM sesiones_usuario s JOIN Autenticacion a ON a.usuario_id=s.usuario_id WHERE s.jti=? AND s.usuario_id=?")) {
            q.setString(1,jti); q.setLong(2,usuarioId);
            try(var rows=q.executeQuery()) {
                if(!rows.next() || rows.getBoolean("revocada") || rows.getBoolean("aprobada")!=aprobada
                        || !rows.getTimestamp("expira_en",utc()).toInstant().isAfter(now))return false;
            }
            try(var permisos=c.prepareStatement("SELECT r.nombre FROM AutenticacionRol ar JOIN Rol r ON r.id=ar.rol_id JOIN Autenticacion a ON a.id=ar.autenticacion_id WHERE a.usuario_id=? AND r.activo=true")) {
                permisos.setLong(1,usuarioId);var vigentes=new HashSet<String>();
                try(var rows=permisos.executeQuery()){while(rows.next())vigentes.add(rows.getString(1));}
                return vigentes.equals(new HashSet<>(roles));
            }
        } catch(SQLException ex) { return false; } // Sin estado compartido no se acepta una sesion.
    }
    public void registrar(String jti, Long usuarioId, Instant expires) {
        try(var c=DriverManager.getConnection(url,username,password);
            var q=c.prepareStatement("INSERT INTO sesiones_usuario(jti,usuario_id,expira_en,revocada) VALUES (?,?,?,false)")) {
            q.setString(1,jti);q.setLong(2,usuarioId);q.setTimestamp(3,Timestamp.from(expires),utc());q.executeUpdate();
        } catch(SQLException ex) { throw indisponible(); }
    }
    public void revocar(String jti, Long usuarioId) {
        try(var c=DriverManager.getConnection(url,username,password);
            var q=c.prepareStatement("UPDATE sesiones_usuario SET revocada=true WHERE jti=? AND usuario_id=?")) {
            q.setString(1,jti);q.setLong(2,usuarioId);q.executeUpdate();
        } catch(SQLException ex) { throw indisponible(); }
    }
    public void revocarUsuario(Long usuarioId) {
        try(var c=DriverManager.getConnection(url,username,password);
            var q=c.prepareStatement("UPDATE sesiones_usuario SET revocada=true WHERE usuario_id=?")) {
            q.setLong(1,usuarioId);q.executeUpdate();
        } catch(SQLException ex) { throw indisponible(); }
    }
    public void suspenderUsuario(Long usuarioId) {
        try(var c=DriverManager.getConnection(url,username,password);
            var q=c.prepareStatement("UPDATE Autenticacion SET aprobada=false, version=version+1 WHERE usuario_id=?")) {
            q.setLong(1,usuarioId);q.executeUpdate();
        }catch(SQLException ex){throw indisponible();}
        revocarUsuario(usuarioId);
    }
    public void revocarTodas() {
        try(var c=DriverManager.getConnection(url,username,password);
            var q=c.prepareStatement("UPDATE sesiones_usuario SET revocada=true WHERE revocada=false")) { q.executeUpdate(); }
        catch(SQLException ex) { throw indisponible(); }
    }
    private static ResponseStatusException indisponible() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"No fue posible verificar o actualizar la sesion");
    }
}
