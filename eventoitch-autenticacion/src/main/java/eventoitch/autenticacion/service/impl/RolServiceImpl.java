package eventoitch.autenticacion.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import eventoitch.autenticacion.dto.request.RolDescripcionRequestDto;
import eventoitch.autenticacion.dto.response.RolResponseDto;
import eventoitch.autenticacion.entity.Autenticacion;
import eventoitch.autenticacion.entity.AutenticacionRol;
import eventoitch.autenticacion.entity.AutenticacionRolId;
import eventoitch.autenticacion.entity.Rol;
import eventoitch.autenticacion.mapper.RolMapper;
import eventoitch.autenticacion.repository.AutenticacionRolRepository;
import eventoitch.autenticacion.repository.RolRepository;
import eventoitch.autenticacion.service.ReglasRolesUsuario;
import eventoitch.autenticacion.repository.SesionUsuarioRepository;
import eventoitch.autenticacion.service.RolService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RolServiceImpl implements RolService {
    private final RolRepository rolRepository;
    private final AutenticacionRolRepository enlacesRepository;
    private final EntityManager entityManager;
    private final SesionUsuarioRepository sesionesRepository;

    @Override
    @Transactional
    public void inicializarCatalogo() {
        List<Rol> existentes = rolRepository.findAll();
        if (estructuraValida(existentes)) {
            return;
        }
        Map<String, String> descripciones = new HashMap<>();
        for (Rol rol : existentes) {
            String nombre = nombreCanonico(rol.getNombre());
            if (ReglasRolesUsuario.CATALOGO.contains(nombre) && rol.getDescripcion() != null) {
                descripciones.putIfAbsent(nombre, rol.getDescripcion());
            }
        }
        Map<Long, Set<String>> asignaciones = new HashMap<>();
        Set<Long> promocionesAnteriores = new HashSet<>();
        for (AutenticacionRol enlace : enlacesRepository.findAll()) {
            if (!Boolean.TRUE.equals(enlace.getRol().getActivo())) {
                continue;
            }
            if (List.of("ROLE_ESTUDIANTE_ORGANIZADOR", "ROLE_DOCENTE_ORGANIZADOR").contains(enlace.getRol().getNombre())) {
                promocionesAnteriores.add(enlace.getAutenticacion().getId());
            }
            String nombre = nombreCanonico(enlace.getRol().getNombre());
            if (ReglasRolesUsuario.CATALOGO.contains(nombre)) {
                asignaciones.computeIfAbsent(enlace.getAutenticacion().getId(), id -> new HashSet<>()).add(nombre);
            }
        }
        // Los IDs anteriores nunca conceden permisos nuevos por coincidencia numerica.
        sesionesRepository.revocarTodas();
        enlacesRepository.deleteAllInBatch();
        rolRepository.deleteAllInBatch();
        entityManager.flush();
        entityManager.clear();
        Map<String, Rol> nuevos = new HashMap<>();
        for (int indice = 0; indice < ReglasRolesUsuario.CATALOGO.size(); indice++) {
            String nombre = ReglasRolesUsuario.CATALOGO.get(indice);
            Rol rol = new Rol((long) indice + 1, nombre,
                descripciones.getOrDefault(nombre, "Permisos de " + nombre), true, new ArrayList<>());
            entityManager.persist(rol);
            nuevos.put(nombre, rol);
        }
        entityManager.flush();
        for (Map.Entry<Long, Set<String>> asignacion : asignaciones.entrySet()) {
            Autenticacion cuenta = entityManager.find(Autenticacion.class, asignacion.getKey());
            if (promocionesAnteriores.contains(cuenta.getId())
                    && cuenta.getSolicitudOrganizador() == eventoitch.autenticacion.entity.EstadoSolicitudOrganizador.SIN_SOLICITUD) {
                cuenta.setSolicitudOrganizador(eventoitch.autenticacion.entity.EstadoSolicitudOrganizador.APROBADA);
            }
            for (String nombre : asignacion.getValue()) {
                Rol rol = nuevos.get(nombre);
                AutenticacionRol enlace = new AutenticacionRol(
                    new AutenticacionRolId(cuenta.getId(), rol.getId()), cuenta, rol);
                entityManager.persist(enlace);
            }
        }
        entityManager.flush();
        if (!estructuraValida(rolRepository.findAll())) {
            throw new IllegalStateException("No se pudo reconstruir el catalogo fijo de roles");
        }
    }

    private boolean estructuraValida(List<Rol> roles) {
        if (roles.size() != ReglasRolesUsuario.CATALOGO.size()) {
            return false;
        }
        for (int indice = 0; indice < ReglasRolesUsuario.CATALOGO.size(); indice++) {
            long id = indice + 1L;
            String nombre = ReglasRolesUsuario.CATALOGO.get(indice);
            if (roles.stream().noneMatch(rol -> Long.valueOf(id).equals(rol.getId())
                    && nombre.equals(rol.getNombre()) && Boolean.TRUE.equals(rol.getActivo()))) {
                return false;
            }
        }
        return true;
    }

    private String nombreCanonico(String nombre) {
        return switch (nombre) {
            case "ROLE_ADMIN" -> "ROLE_ADMINISTRADOR";
            case "ROLE_INVITADO" -> "ROLE_GENERAL_INVITADO";
            case "ROLE_ESTUDIANTE_ORGANIZADOR", "ROLE_DOCENTE_ORGANIZADOR" -> "ROLE_ORGANIZADOR";
            default -> nombre;
        };
    }

    @Override
    @Transactional
    public RolResponseDto modificarDescripcion(Long id, RolDescripcionRequestDto dto) {
        Rol rol = rolRepository.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Rol inexistente"));
        rol.setDescripcion(dto.descripcion());
        return RolMapper.mapToRolResponseDto(rolRepository.save(rol));
    }
}
