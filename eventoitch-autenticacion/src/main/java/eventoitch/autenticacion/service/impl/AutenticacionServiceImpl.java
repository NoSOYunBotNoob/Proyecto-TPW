package eventoitch.autenticacion.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import eventoitch.autenticacion.client.UsuarioClient;
import eventoitch.autenticacion.dto.request.*;
import eventoitch.autenticacion.dto.response.*;
import eventoitch.autenticacion.entity.*;
import eventoitch.autenticacion.mapper.AutenticacionMapper;
import eventoitch.autenticacion.repository.*;
import eventoitch.autenticacion.security.*;
import eventoitch.autenticacion.service.AutenticacionService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;

@Service @RequiredArgsConstructor
public class AutenticacionServiceImpl implements AutenticacionService {
    private final AutenticacionRepository autenticacionRepository;
    private final RolRepository rolRepository;
    private final AutenticacionRolRepository autenticacionRolRepository;
    private final UsuarioClient usuarioClient;
    private final PasswordEncoder passwordEncoder;
    private final JwtUsuarios jwt;
    private final SesionesUsuario sesiones;

    @Override @Transactional
    public AutenticacionResponseDto crearAutenticacion(AutenticacionRequestDto dto) {
        var usuario=buscarUsuarioActivo(dto.getUsuarioId());
        if(autenticacionRepository.existsByUsuarioId(dto.getUsuarioId()) || autenticacionRepository.existsByUsername(dto.getUsername()))
            throw error(HttpStatus.CONFLICT,"El usuario o username ya tiene credenciales");
        var cuenta=new Autenticacion();
        cuenta.setUsuarioId(dto.getUsuarioId());cuenta.setUsername(dto.getUsername());
        cuenta.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        cuenta.setAprobada(Boolean.TRUE.equals(dto.getAprobada()));cuenta.setAutenticacionRoles(new ArrayList<>());
        autenticacionRepository.save(cuenta);sincronizarRoles(cuenta,usuario.getTipoUsuario());
        return respuesta(cuenta);
    }
    @Override @Transactional(readOnly=true)
    public List<AutenticacionResponseDto> listarTodasAutenticaciones(){return autenticacionRepository.findAll().stream().map(this::respuesta).toList();}
    @Override @Transactional(readOnly=true)
    public AutenticacionResponseDto buscarAutenticacionPorId(Long id){return respuesta(buscar(id));}
    @Transactional(readOnly=true)
    public AutenticacionResponseDto buscarMiAutenticacion(Long usuarioId){return respuesta(porUsuario(usuarioId));}
    @Override @Transactional
    public AutenticacionResponseDto modificarAutenticacion(Long id,AutenticacionRequestDto dto){
        var cuenta=buscar(id);
        if(!cuenta.getUsuarioId().equals(dto.getUsuarioId()))throw error(HttpStatus.BAD_REQUEST,"No se puede reasignar una cuenta a otra persona");
        cambiarCredenciales(cuenta,dto.getUsername(),dto.getPassword());
        return respuesta(cuenta);
    }
    @Transactional
    public AutenticacionResponseDto modificarMiAutenticacion(Long usuarioId,CredencialesRequestDto dto){
        var cuenta=porUsuario(usuarioId);
        if(!passwordEncoder.matches(dto.getPasswordActual(),cuenta.getPasswordHash()))throw error(HttpStatus.UNAUTHORIZED,"Credenciales incorrectas");
        cambiarCredenciales(cuenta,dto.getUsername(),dto.getPasswordNueva());return respuesta(cuenta);
    }
    private void cambiarCredenciales(Autenticacion cuenta,String username,String password){
        if(!cuenta.getUsername().equals(username) && autenticacionRepository.existsByUsername(username))throw error(HttpStatus.CONFLICT,"El username ya existe");
        sesiones.revocarUsuario(cuenta.getUsuarioId());
        cuenta.setUsername(username);
        if(password!=null&&!password.isBlank())cuenta.setPasswordHash(passwordEncoder.encode(password));
        autenticacionRepository.save(cuenta);
    }
    @Override @Transactional
    public void eliminarAutenticacion(Long id){var cuenta=buscar(id);sesiones.revocarUsuario(cuenta.getUsuarioId());autenticacionRepository.delete(cuenta);}

    @Transactional
    public LoginResponseDto iniciarSesion(LoginRequestDto dto){
        var cuenta=autenticacionRepository.findByUsername(dto.getUsername()).orElseThrow(()->error(HttpStatus.UNAUTHORIZED,"Credenciales incorrectas"));
        if(!passwordEncoder.matches(dto.getPassword(),cuenta.getPasswordHash()))throw error(HttpStatus.UNAUTHORIZED,"Credenciales incorrectas");
        var usuario=buscarUsuarioActivo(cuenta.getUsuarioId());
        List<String> roles=sincronizarRoles(cuenta,usuario.getTipoUsuario());
        var token=jwt.emitir(cuenta.getUsername(),cuenta.getUsuarioId(),usuario.getTipoUsuario(),Boolean.TRUE.equals(cuenta.getAprobada()),roles);
        cuenta.setUltimoAcceso(LocalDateTime.ofInstant(token.getIssuedAt(),jwt.zona()));
        autenticacionRepository.save(cuenta);
        var duracion=java.time.Duration.between(token.getIssuedAt(),token.getExpiresAt());
        String legible=duracion.toHours()+" h "+duracion.toMinutesPart()+" min "+duracion.toSecondsPart()+" s";
        return new LoginResponseDto(token.getTokenValue(),"Bearer",token.getIssuedAt().atZone(jwt.zona()),token.getExpiresAt().atZone(jwt.zona()),
            legible,duracion.toSeconds(),jwt.zona().getId(),cuenta.getUsuarioId(),usuario.getTipoUsuario(),Boolean.TRUE.equals(cuenta.getAprobada()),roles);
    }
    @Transactional
    public AutenticacionResponseDto aprobar(Long id,boolean aprobada){
        var cuenta=buscar(id);var usuario=buscarUsuarioActivo(cuenta.getUsuarioId());
        sesiones.revocarUsuario(cuenta.getUsuarioId());cuenta.setAprobada(aprobada);
        sincronizarRoles(cuenta,usuario.getTipoUsuario());return respuesta(cuenta);
    }
    @Override @Transactional
    public AutenticacionResponseDto asignarRol(Long id,Long rolId){
        var cuenta=buscar(id);var usuario=buscarUsuarioActivo(cuenta.getUsuarioId());
        var rol=rolRepository.findById(rolId).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Rol inexistente"));
        if(!Boolean.TRUE.equals(rol.getActivo()) || !RolesUsuario.paraTipo(usuario.getTipoUsuario(),Boolean.TRUE.equals(cuenta.getAprobada())).contains(rol.getNombre()))
            throw error(HttpStatus.BAD_REQUEST,"Rol incompatible con el tipo o aprobacion de la cuenta; use el ascenso de Usuarios");
        if(cuenta.getAutenticacionRoles().stream().anyMatch(r->r.getRol().getId().equals(rolId)))throw error(HttpStatus.CONFLICT,"El rol ya esta asignado");
        sesiones.revocarUsuario(cuenta.getUsuarioId());sincronizarRoles(cuenta,usuario.getTipoUsuario());return respuesta(cuenta);
    }
    @Override @Transactional
    public AutenticacionResponseDto eliminarRol(Long id,Long rolId){
        var cuenta=buscar(id);var usuario=buscarUsuarioActivo(cuenta.getUsuarioId());
        var rol=rolRepository.findById(rolId).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Rol inexistente"));
        if(RolesUsuario.paraTipo(usuario.getTipoUsuario(),Boolean.TRUE.equals(cuenta.getAprobada())).contains(rol.getNombre()))
            throw error(HttpStatus.BAD_REQUEST,"No se puede retirar un rol requerido por el tipo; no se permiten descensos");
        var enlace=cuenta.getAutenticacionRoles().stream().filter(r->r.getRol().getId().equals(rolId)).findFirst()
            .orElseThrow(()->error(HttpStatus.NOT_FOUND,"La cuenta no tiene ese rol"));
        sesiones.revocarUsuario(cuenta.getUsuarioId());cuenta.getAutenticacionRoles().remove(enlace);autenticacionRolRepository.delete(enlace);return respuesta(cuenta);
    }
    private List<String> sincronizarRoles(Autenticacion cuenta,String tipo){
        List<String> esperados=RolesUsuario.paraTipo(tipo,Boolean.TRUE.equals(cuenta.getAprobada()));
        List<Rol> catalogo=esperados.stream().map(nombre->rolRepository.findByNombre(nombre)
            .filter(r->Boolean.TRUE.equals(r.getActivo())).orElseThrow(()->error(HttpStatus.FORBIDDEN,"La cuenta requiere un rol activo no disponible"))).toList();
        var obsoletos=cuenta.getAutenticacionRoles().stream().filter(r->!esperados.contains(r.getRol().getNombre())).toList();
        if(!obsoletos.isEmpty())sesiones.revocarUsuario(cuenta.getUsuarioId());
        cuenta.getAutenticacionRoles().removeAll(obsoletos);autenticacionRolRepository.deleteAll(obsoletos);autenticacionRolRepository.flush();
        for(Rol rol:catalogo){
            if(cuenta.getAutenticacionRoles().stream().noneMatch(r->r.getRol().getId().equals(rol.getId()))){
                sesiones.revocarUsuario(cuenta.getUsuarioId());
                var enlace=new AutenticacionRol(new AutenticacionRolId(cuenta.getId(),rol.getId()),cuenta,rol);
                autenticacionRolRepository.save(enlace);cuenta.getAutenticacionRoles().add(enlace);
            }
        }
        return esperados;
    }
    private Autenticacion buscar(Long id){return autenticacionRepository.findById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Cuenta inexistente"));}
    private Autenticacion porUsuario(Long id){return autenticacionRepository.findByUsuarioId(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Cuenta inexistente"));}
    private AutenticacionResponseDto respuesta(Autenticacion cuenta){
        var dto=AutenticacionMapper.mapToAutenticacionResponseDto(cuenta);dto.setAprobada(cuenta.getAprobada());return dto;
    }
    private UsuarioResponseDto buscarUsuarioActivo(Long id){
        try{
            var usuario=usuarioClient.buscarUsuarioPorId(id);
            if(usuario==null||!id.equals(usuario.getUsuarioId()))throw error(HttpStatus.BAD_GATEWAY,"Respuesta de Usuarios incompatible");
            if(!Boolean.TRUE.equals(usuario.getEstatus()))throw error(HttpStatus.FORBIDDEN,"Usuario inactivo");
            return usuario;
        }catch(FeignException.NotFound ex){throw error(HttpStatus.NOT_FOUND,"Usuario inexistente");}
        catch(FeignException ex){throw error(HttpStatus.SERVICE_UNAVAILABLE,"Usuarios no disponible");}
    }
    private static ResponseStatusException error(HttpStatus status,String mensaje){return new ResponseStatusException(status,mensaje);}
}
