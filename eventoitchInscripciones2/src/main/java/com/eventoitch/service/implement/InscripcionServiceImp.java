package com.eventoitch.service.implement;
import java.util.List;
import com.eventoitch.client.EventoApi;
import com.eventoitch.security.Identidad;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.function.Supplier;
import com.eventoitch.client.AgendaClient;
import com.eventoitch.client.EspacioClient;
import com.eventoitch.client.EventoClient;
import com.eventoitch.client.UsuarioClient;
import com.eventoitch.dto.InscripcionDto;
import com.eventoitch.entity.CupoEvento;
import com.eventoitch.entity.EstadoInscripcion;
import com.eventoitch.entity.Inscripcion;
import com.eventoitch.exception.ApiException;
import com.eventoitch.mapper.InscripcionMapper;
import com.eventoitch.repository.CupoEventoRepository;
import com.eventoitch.repository.InscripcionRepository;
import com.eventoitch.service.InscripcionService;
import feign.FeignException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import feign.codec.DecodeException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InscripcionServiceImp implements InscripcionService {
    private final EventoApi eventosAcceso;
    private final InscripcionRepository repository;
    private final EventoClient eventos;
    private final UsuarioClient usuarios;
    private final EspacioClient espacios;
    private final CupoEventoRepository cupos;
    private final AgendaClient agendas;
    private final com.eventoitch.notificaciones.AvisosInscripciones avisos;
    private final com.eventoitch.repository.SolicitudParticipacionRepository solicitudesParticipacion;
    private static final long CERROJO_INSCRIPCIONES = 0L;

    public InscripcionDto buscar(Long eventoId, Long estudianteId, Long agendaId) {
        id(eventoId);
        id(estudianteId);
        if (agendaId != null) id(agendaId);
        List<Inscripcion> coincidencias = repository.filtrar(eventoId, estudianteId, null, agendaId,
            org.springframework.data.domain.PageRequest.of(0, 2));
        if (coincidencias.isEmpty())
            throw new ApiException(HttpStatus.NOT_FOUND, "Inscripcion inexistente para evento, estudiante y agenda");
        if (coincidencias.size() > 1)
            throw new ApiException(HttpStatus.CONFLICT, "El estudiante tiene varias agendas de este evento; indique agendaId");
        return conNombre(respuesta(coincidencias.getFirst()));
    }

    public List<InscripcionDto> listar(Long eventoId, Long estudianteId, EstadoInscripcion estado,
        Long agendaId, Pageable pagina) {
        if (eventoId != null) id(eventoId);
        if (estudianteId != null) id(estudianteId);
        if (agendaId != null) id(agendaId);
        return (pagina.getSort().isSorted()
            ? repository.filtrarOrdenado(eventoId, estudianteId, estado, agendaId, pagina)
            : repository.filtrar(eventoId, estudianteId, estado, agendaId, pagina))
            .stream().map(this::respuesta).toList();
    }

    public InscripcionDto obtener(Long id) { return conNombre(respuesta(buscar(id))); }

    private Inscripcion buscar(Long id) {
        id(id);
        return repository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Inscripcion inexistente"));
    }

    private CupoEvento bloquear(Long eventoId) {
        id(eventoId);
        // También serializa admisiones y promociones de eventos distintos para el mismo alumno.
        cupos.asegurar(CERROJO_INSCRIPCIONES);
        cupos.asegurar(eventoId);
        return cupos.bloquear(eventoId);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public InscripcionDto crear(InscripcionDto dto) {
        id(dto.getAgendaId());
        // El evento es derivado. La segunda lectura, bajo cerrojo, confirma que no cambió.
        AgendaClient.Agenda agendaInicial = consultar("Agenda", () -> agendas.obtener(dto.getAgendaId()));
        CupoEvento cupo = bloquear(agendaInicial.eventoId());
        AgendaClient.Agenda agenda = validarAgenda(dto.getAgendaId(), cupo.getEventoId());
        validarApertura(agenda);
        if (dto.getEventoId() != null && !dto.getEventoId().equals(agenda.eventoId()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "El evento no corresponde a la agenda");
        dto.setEventoId(agenda.eventoId());
        Inscripcion anterior = repository.findIncludingEliminadosByAgendaIdAndEstudianteId(agenda.id(), dto.getEstudianteId()).orElse(null);
        if (anterior != null && !Boolean.TRUE.equals(anterior.getEliminado()))
            throw new ApiException(HttpStatus.CONFLICT, "El estudiante ya tiene una inscripcion para esta agenda; utilice PUT");
        cupo.setCapacidad(validar(dto, agenda));
        validarHorario(agenda.id(), dto.getEstudianteId(), null);
        // Primero se atiende a quienes ya estaban esperando.
        promover(cupo, agenda.espacioId());
        Inscripcion entidad = anterior == null ? InscripcionMapper.toEntity(dto) : anterior;
        entidad.setAgendaId(agenda.id());
        entidad.setEsperaManual(false);
        entidad.setEliminado(false);
        entidad.setFechaEliminacion(null);
        entidad.setEstado(dto.getEstado() == EstadoInscripcion.CANCELADO
            ? EstadoInscripcion.CANCELADO : EstadoInscripcion.EN_LISTA_ESPERA);
        entidad.setFechaEntradaEspera(entidad.getEstado() == EstadoInscripcion.EN_LISTA_ESPERA ? LocalDateTime.now() : null);
        entidad = repository.saveAndFlush(entidad);
        promover(cupo, agenda.espacioId());
        if (entidad.getEstado() == EstadoInscripcion.EN_LISTA_ESPERA)
            avisos.registrar(entidad,"Solicitud en lista de espera","Tu solicitud ingreso a la lista de espera. Consulta tu posicion actual en Inscripciones.");
        return respuesta(entidad);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public InscripcionDto actualizar(Long id, InscripcionDto dto) {
        id(id);
        Long eventoId = repository.eventoDe(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Inscripcion inexistente"));
        CupoEvento cupo = bloquear(eventoId);
        // Refrescar tras adquirir el cerrojo evita estados leidos antes de otro escritor.
        Inscripcion entidad = repository.findByIdAndEliminadoFalse(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Inscripcion inexistente"));
        if ((dto.getEventoId() != null && !entidad.getEventoId().equals(dto.getEventoId()))
            || !entidad.getEstudianteId().equals(dto.getEstudianteId()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Evento y estudiante no pueden cambiar; cree otra inscripcion");
        EstadoInscripcion estadoAnterior = entidad.getEstado();
        Long agendaAnterior = entidad.getAgendaId();
        EstadoInscripcion destino = dto.getEstado() == null ? entidad.getEstado() : dto.getEstado();
        Long espacioValidado = null;
        if (dto.getEstado() != null) entidad.setEsperaManual(destino == EstadoInscripcion.EN_LISTA_ESPERA);
        if (destino == EstadoInscripcion.CANCELADO) {
            entidad.setEstado(destino);
            entidad.setFechaEntradaEspera(null);
        } else {
            dto.setEventoId(eventoId);
            Long agendaId = dto.getAgendaId() == null ? entidad.getAgendaId() : dto.getAgendaId();
            AgendaClient.Agenda agenda = validarAgenda(agendaId, eventoId);
            java.util.Optional<Inscripcion> existente = repository.findIncludingEliminadosByAgendaIdAndEstudianteId(agendaId, entidad.getEstudianteId());
            if (existente.isPresent() && !existente.get().getId().equals(entidad.getId()))
                throw new ApiException(HttpStatus.CONFLICT, "El estudiante ya tiene una inscripcion para esta agenda; actualice o restaure esa inscripcion");
            if (!Objects.equals(agendaId, entidad.getAgendaId()) || entidad.getEstado() == EstadoInscripcion.CANCELADO)
                validarApertura(agenda);
            validarHorario(agendaId, entidad.getEstudianteId(), entidad.getId());
            entidad.setAgendaId(agendaId);
            cupo.setCapacidad(validar(dto, agenda));
            espacioValidado = agenda.espacioId();
            // Un PUT de INSCRITO sobre alguien en espera no permite saltarse la cola.
            if (destino == EstadoInscripcion.EN_LISTA_ESPERA || entidad.getEstado() != EstadoInscripcion.INSCRITO) {
                if (entidad.getEstado() != EstadoInscripcion.EN_LISTA_ESPERA)
                    entidad.setFechaEntradaEspera(LocalDateTime.now());
                entidad.setEstado(EstadoInscripcion.EN_LISTA_ESPERA);
            }
        }
        repository.saveAndFlush(entidad);
        if (espacioValidado == null) promoverSiDisponible(cupo);
        else promover(cupo, espacioValidado);
        if (entidad.getEstado() == EstadoInscripcion.CANCELADO && estadoAnterior != EstadoInscripcion.CANCELADO)
            avisos.registrar(entidad,"Inscripcion cancelada","Tu inscripcion fue cancelada.");
        else if (!Objects.equals(agendaAnterior, entidad.getAgendaId()))
            avisos.registrar(entidad,"Agenda de inscripcion actualizada","Tu inscripcion fue asignada a otra agenda. Consulta su horario actualizado.");
        return respuesta(entidad);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void eliminar(Long id) {
        id(id);
        Long eventoId = repository.eventoDe(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Inscripcion inexistente"));
        CupoEvento cupo = bloquear(eventoId);
        Inscripcion entidad = buscar(id);
        avisos.registrar(entidad,"Baja de inscripcion","Tu inscripcion fue dada de baja.");
        entidad.setEliminado(true);
        entidad.setFechaEliminacion(LocalDateTime.now());
        entidad.setFechaEntradaEspera(null);
        repository.saveAndFlush(entidad);
        promoverSiDisponible(cupo);
    }

    /** Reintenta colas antiguas y actualiza capacidad si se cambia el catalogo. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void conciliar(Long eventoId) {
        CupoEvento cupo = bloquear(eventoId);
        Capacidad disponible = capacidad(eventoId);
        cupo.setCapacidad(disponible.capacidad());
        promover(cupo, disponible.espacioId());
    }

    private void promoverSiDisponible(CupoEvento cupo) {
        Capacidad disponible;
        try {
            disponible = capacidad(cupo.getEventoId());
        } catch (ApiException ex) {
            // La baja se conserva. El conciliador reintentará cuando el catálogo esté disponible.
            return;
        }
        cupo.setCapacidad(disponible.capacidad());
        promover(cupo, disponible.espacioId());
    }

    private void promover(CupoEvento cupo, Long espacioId) {
        // Cada agenda dispone del cupo completo del evento. El cerrojo compartido
        // sigue protegiendo las admisiones y los cruces de horario del estudiante.
        List<Long> agendaIds = repository.filtrar(cupo.getEventoId(), null, null, null, Pageable.unpaged())
            .stream().map(Inscripcion::getAgendaId).filter(Objects::nonNull).distinct().sorted().toList();
        for (Long agendaId : agendaIds) promoverAgenda(cupo, espacioId, agendaId);
    }

    private void promoverAgenda(CupoEvento cupo, Long espacioId, Long agendaId) {
        List<Inscripcion> inscritos = repository.findByEventoIdAndAgendaIdAndEstadoAndEliminadoFalseOrderByFechaInscripcionAscIdAsc(
            cupo.getEventoId(), agendaId, EstadoInscripcion.INSCRITO);
        LocalDateTime ahora = LocalDateTime.now();
        for (int n = cupo.getCapacidad(); n < inscritos.size(); n++) {
            Inscripcion i = inscritos.get(n);
            i.setEstado(EstadoInscripcion.EN_LISTA_ESPERA);
            i.setFechaEntradaEspera(ahora);
            avisos.registrar(i,"Cambio a lista de espera","El cupo de la agenda se redujo. Tu inscripcion paso a lista de espera.");
        }
        repository.flush();
        long ocupados = repository.countByEventoIdAndAgendaIdAndEstadoAndEliminadoFalse(cupo.getEventoId(), agendaId, EstadoInscripcion.INSCRITO);
        long libres = Math.max(0L, (long)cupo.getCapacidad() - ocupados);
        if (libres == 0) return;
        for (Inscripcion i : repository.filtrar(cupo.getEventoId(), null, EstadoInscripcion.EN_LISTA_ESPERA, agendaId, Pageable.unpaged())) {
            if (libres == 0) break;
            if (i.isEsperaManual() || i.getAgendaId() == null) continue;
            AgendaClient.Agenda agenda = consultar("Agenda", () -> agendas.bloquear(i.getAgendaId()));
            if (!agenda.reservada() || !agenda.eventoId().equals(i.getEventoId())
                || !espacioId.equals(agenda.espacioId())) continue;
            UsuarioClient.Usuario participante = consultar("Usuarios", () -> usuarios.obtener(i.getEstudianteId()));
            if (!Objects.equals(participante.id(), i.getEstudianteId()) || participante.tipoUsuario() == null
                || participante.activo() == null) throw contrato("Usuarios");
            // Conservar la politica previa del estudiante; para los nuevos perfiles
            // no se confirma una espera sin la aprobacion de esa misma agenda.
            if (!participante.esEstudiante() && !participanteHabilitado(participante, agenda.id())) continue;
            if (conflictoHorario(agenda.id(), i.getEstudianteId(), i.getId())) continue;
            libres--;
            i.setEstado(EstadoInscripcion.INSCRITO);
            avisos.registrar(i,"Inscripcion confirmada","Tu lugar esta confirmado. Consulta la fecha y horario de tu agenda.");
            i.setFechaEntradaEspera(null);
        }
        repository.flush();
    }

    private InscripcionDto respuesta(Inscripcion entity) {
        InscripcionDto dto = InscripcionMapper.toDto(entity);
        if (entity.getEstado() == EstadoInscripcion.EN_LISTA_ESPERA && !Boolean.TRUE.equals(entity.getEliminado())) {
            List<Inscripcion> cola = repository.filtrar(entity.getEventoId(), null, EstadoInscripcion.EN_LISTA_ESPERA,
                entity.getAgendaId(), Pageable.unpaged()).stream()
                .filter(i -> Objects.equals(i.getAgendaId(), entity.getAgendaId())).toList();
            for (int n = 0; n < cola.size(); n++)
                if (Objects.equals(cola.get(n).getId(), entity.getId())) { dto.setPosicionEspera((long)n + 1);
                break;
            }
        }
        return dto;
    }

    private int validar(InscripcionDto dto, AgendaClient.Agenda agenda) {
        Capacidad disponible = capacidad(dto.getEventoId());
        if (!disponible.espacioId().equals(agenda.espacioId()))
            throw new ApiException(HttpStatus.CONFLICT, "El espacio de la agenda no coincide con el evento");
        UsuarioClient.Usuario usuario = consultar("Usuarios", () -> usuarios.obtener(dto.getEstudianteId()));
        if (!Objects.equals(usuario.id(), dto.getEstudianteId()) || usuario.tipoUsuario() == null || usuario.activo() == null) throw contrato("Usuarios");
        validarParticipante(usuario, agenda.id());
        return disponible.capacidad();
    }

    private void validarParticipante(UsuarioClient.Usuario usuario, Long agendaId) {
        if (!participanteHabilitado(usuario, agendaId))
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
            "Se requiere estudiante activo o participante activo con solicitud aprobada para esta agenda");
    }

    private boolean participanteHabilitado(UsuarioClient.Usuario usuario, Long agendaId) {
        boolean perfilParticipante = "DOCENTE".equals(usuario.tipoUsuario())
            || "DOCENTE_ORGANIZADOR".equals(usuario.tipoUsuario()) || "GENERAL_INVITADO".equals(usuario.tipoUsuario());
        // La elegibilidad de roles se decide al solicitar/aprobar. No cancela inscripciones
        // existentes si cambia el rol; cualquier nueva agenda requiere su propia aprobacion.
        boolean aprobado = perfilParticipante && solicitudesParticipacion.existsByAgendaIdAndSolicitanteIdAndEstado(
            agendaId, usuario.id(), com.eventoitch.entity.EstadoSolicitudParticipacion.APROBADA);
        return Boolean.TRUE.equals(usuario.activo()) && (usuario.esEstudiante() || aprobado);
    }

    public void validarAgendaSolicitud(Long agendaId, Long eventoId) {
        AgendaClient.Agenda agenda = validarAgenda(agendaId, eventoId);
        validarApertura(agenda);
        Capacidad disponible = capacidad(eventoId);
        if (!Objects.equals(disponible.espacioId(), agenda.espacioId()))
            throw new ApiException(HttpStatus.CONFLICT, "La sede de la agenda no corresponde al evento");
        List<AgendaClient.Sesion> sesiones = consultar("Agenda", () -> agendas.sesiones(agendaId));
        if (sesiones.isEmpty()) throw new ApiException(HttpStatus.CONFLICT, "La agenda no tiene sesiones reservadas");
    }

    private record Capacidad(Long espacioId, int capacidad) {}

    private Capacidad capacidad(Long eventoId) {
        EventoClient.Evento evento = consultar("Eventos", () -> eventos.obtener(eventoId));
        if (evento == null || !Objects.equals(evento.id(), eventoId) || evento.activo() == null
            || evento.estado() == null || evento.estado().isBlank() || evento.espacioId() == null || evento.espacioId() <= 0
            || evento.cupoMaximo() == null || evento.cupoMaximo() < 0) throw contrato("Eventos");
        if ("FINALIZADO".equals(evento.estado()))
            throw new ApiException(HttpStatus.CONFLICT, "El evento esta finalizado y no admite solicitudes ni promociones");
        if (!evento.activo()) throw new ApiException(HttpStatus.CONFLICT, "El evento no esta activo");
        EspacioClient.Espacio espacio = consultar("Espacios", () -> espacios.obtener(evento.espacioId()));
        if (!Objects.equals(espacio.id(), evento.espacioId()) || espacio.estado() == null || espacio.estatus() == null) throw contrato("Espacios");
        if (espacio.estatus() != 1 || !"DISPONIBLE".equalsIgnoreCase(espacio.estado()))
            throw new ApiException(HttpStatus.CONFLICT, "El espacio no esta disponible");
        return new Capacidad(espacio.id(), evento.cupoMaximo());
    }

    private AgendaClient.Agenda validarAgenda(Long agendaId, Long eventoId) {
        id(agendaId);
        AgendaClient.Agenda agenda = consultar("Agenda", () -> agendas.bloquear(agendaId));
        if (!agenda.reservada() || !agenda.eventoId().equals(eventoId))
            throw new ApiException(HttpStatus.CONFLICT, "La agenda no esta reservada para este evento");
        return agenda;
    }

    private void validarApertura(AgendaClient.Agenda agenda) {
        LocalDateTime ahora = LocalDateTime.now(java.time.ZoneId.of("America/Mexico_City"));
        if (!agenda.publicada() || agenda.inicio() == null || agenda.fin() == null
            || ahora.isBefore(agenda.inicio()) || !ahora.isBefore(agenda.fin()))
            throw new ApiException(HttpStatus.CONFLICT, "El periodo de inscripcion de la agenda no esta abierto");
    }

    private void validarHorario(Long agendaId, Long estudianteId, Long excluir) {
        if (conflictoHorario(agendaId, estudianteId, excluir))
            throw new ApiException(HttpStatus.CONFLICT,
            "La agenda no tiene sesiones reservadas o existe un conflicto de horario");
    }

    private boolean conflictoHorario(Long agendaId, Long estudianteId, Long excluir) {
        List<AgendaClient.Sesion> nuevas = consultar("Agenda", () -> agendas.sesiones(agendaId));
        if (nuevas.isEmpty()) return true;
        for (Inscripcion actual : repository.filtrar(null, estudianteId, EstadoInscripcion.INSCRITO, null, Pageable.unpaged())) {
            if (Objects.equals(actual.getId(), excluir)) continue;
            // Una inscripción histórica requiere asignación explícita antes de comparar horarios.
            if (actual.getAgendaId() == null) return true;
            List<AgendaClient.Sesion> ocupadas = consultar("Agenda", () -> agendas.sesiones(actual.getAgendaId()));
            if (nuevas.stream().anyMatch(n -> ocupadas.stream().anyMatch(n::cruza))) return true;
        }
        return false;
    }

    private void id(Long id) {
        if (id == null || id <= 0) throw new ApiException(HttpStatus.BAD_REQUEST, "IDs deben ser positivos");
    }
    private ApiException contrato(String servicio) { return new ApiException(HttpStatus.BAD_GATEWAY, "Respuesta incompleta o incompatible de " + servicio); }
    private <T> T consultar(String servicio, Supplier<T> llamada) {
        try {
            T resultado = llamada.get();
            if (resultado == null) throw contrato(servicio);
            return resultado;
        } catch (DecodeException ex) { throw contrato(servicio);
        } catch (EmptyResultDataAccessException ex) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "El dato solicitado no existe en " + servicio);
        } catch (DataAccessException ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Base de datos de " + servicio + " no disponible");
        } catch (FeignException ex) {
            if (ex.status() == 404) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "El dato solicitado no existe en " + servicio);
            if (ex.status() == -1 || ex.status() == 503 || ex.status() == 504)
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Microservicio " + servicio + " no disponible o sin respuesta");
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Error al consultar " + servicio);
        }
    }


    public boolean puedeGestionarEvento(Long eventoId) {
        if (Identidad.administrador()) { return true; }
        if (!Identidad.organizador() || eventoId == null) { return false; }
        try {
            EventoApi.AccesoEvento evento = eventosAcceso.accesoEvento(eventoId);
            return evento != null && Identidad.usuarioId().equals(evento.organizadorId());
        } catch (feign.FeignException.NotFound ex) {
            // Un evento no disponible para gestion no es una caida del servicio.
            return false;
        } catch (feign.FeignException ex) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No fue posible comprobar el evento a cargo");
        }
    }

    public boolean puedeAccederInscripcion(Long id, boolean permitePropia) {
        if (Identidad.administrador()) { return true; }
        if (id == null) { return false; }
        return repository.findById(id).map(fila -> permitePropia && Identidad.usuarioId().equals(fila.getEstudianteId())
            || puedeGestionarEvento(fila.getEventoId())).orElse(false);
    }

    public boolean puedeConsultarAlumno(Long estudianteId) {
        return Identidad.administrador() || Identidad.organizador()
            || Identidad.usuarioId().equals(estudianteId);
    }

    public boolean puedeBuscarInscripcion(Long estudianteId, Long eventoId) {
        return Identidad.administrador() || Identidad.organizador()
            || Identidad.usuarioId().equals(estudianteId);
    }

    public boolean puedeConsultarInscripcion(Long id) {
        if (Identidad.administrador() || Identidad.organizador()) { return true; }
        if (id == null) { return false; }
        return repository.findById(id)
            .map(fila -> Identidad.usuarioId().equals(fila.getEstudianteId())).orElse(false);
    }

    public boolean puedeConsultarInscripcionesEvento() {
        return Identidad.administrador() || Identidad.organizador();
    }

    public void validarSolicitudInscripcion(InscripcionDto dto, boolean modificacion) {
        if (Identidad.interno() || Identidad.administrador()) { return; }
        boolean propia = Identidad.usuarioId().equals(dto.getEstudianteId());
        if (dto.getEstudianteId() == null || !propia && !puedeGestionarEvento(dto.getEventoId())
            || modificacion && !puedeGestionarEvento(dto.getEventoId())) {
            throw new org.springframework.security.access.AccessDeniedException("Inscripcion fuera del alcance del solicitante");
        }
    }

    public List<InscripcionDto> filtrarInscripciones(List<InscripcionDto> filas) {
        // Los organizadores pueden leer otros eventos, pero las escrituras conservan su alcance.
        // La lectura no depende de que Eventos conserve activo cada registro historico.
        List<InscripcionDto> visibles = (Identidad.interno() || Identidad.administrador() || Identidad.organizador())
            ? filas
            : filas.stream().filter(fila -> Identidad.usuarioId().equals(fila.getEstudianteId())).toList();
        return poblarNombres(visibles);
    }

    private InscripcionDto conNombre(InscripcionDto dto) {
        poblarNombres(List.of(dto));
        return dto;
    }

    private List<InscripcionDto> poblarNombres(List<InscripcionDto> filas) {
        if (filas == null || filas.isEmpty()) return filas;
        java.util.Map<Long, String> nombres = new java.util.HashMap<>();
        for (InscripcionDto fila : filas) {
            Long id = fila.getEstudianteId();
            if (id == null) continue;
            if (!nombres.containsKey(id)) {
                String nombre = null;
                try {
                    nombre = usuarios.obtenerNombre(id);
                } catch (RuntimeException ex) {
                    // Un fallo puntual al resolver el nombre no debe impedir listar las inscripciones.
                }
                nombres.put(id, nombre);
            }
            fila.setEstudianteNombre(nombres.get(id));
        }
        return filas;
    }

}
