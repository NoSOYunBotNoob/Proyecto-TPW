package com.eventoitch.service.implement;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Supplier;
import com.eventoitch.client.*;
import com.eventoitch.dto.InscripcionDto;
import com.eventoitch.entity.*;
import com.eventoitch.exception.ApiException;
import com.eventoitch.mapper.InscripcionMapper;
import com.eventoitch.repository.*;
import com.eventoitch.service.InscripcionService;
import feign.FeignException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import feign.codec.DecodeException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InscripcionServiceImp implements InscripcionService {
    private final InscripcionRepository repository;
    private final EventoClient eventos;
    private final UsuarioClient usuarios;
    private final EspacioClient espacios;
    private final CupoEventoRepository cupos;
    private final AgendaClient agendas;
    private final com.eventoitch.notificaciones.AvisosInscripciones avisos;
    private static final long CERROJO_INSCRIPCIONES = 0L;

    public InscripcionDto buscar(Long eventoId, Long estudianteId, Long agendaId) {
        id(eventoId); id(estudianteId);
        if (agendaId != null) id(agendaId);
        var coincidencias = repository.filtrar(eventoId, estudianteId, null, agendaId,
            org.springframework.data.domain.PageRequest.of(0, 2));
        if (coincidencias.isEmpty())
            throw new ApiException(HttpStatus.NOT_FOUND, "Inscripcion inexistente para evento, estudiante y agenda");
        if (coincidencias.size() > 1)
            throw new ApiException(HttpStatus.CONFLICT, "El estudiante tiene varias agendas de este evento; indique agendaId");
        return respuesta(coincidencias.getFirst());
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

    public InscripcionDto obtener(Long id) { return respuesta(buscar(id)); }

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
        var agendaInicial = consultar("Agenda", () -> agendas.obtener(dto.getAgendaId()));
        var cupo = bloquear(agendaInicial.eventoId());
        var agenda = validarAgenda(dto.getAgendaId(), cupo.getEventoId());
        validarApertura(agenda);
        if (dto.getEventoId() != null && !dto.getEventoId().equals(agenda.eventoId()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "El evento no corresponde a la agenda");
        dto.setEventoId(agenda.eventoId());
        var anterior = repository.findIncludingEliminadosByAgendaIdAndEstudianteId(agenda.id(), dto.getEstudianteId()).orElse(null);
        if (anterior != null && !Boolean.TRUE.equals(anterior.getEliminado()))
            throw new ApiException(HttpStatus.CONFLICT, "El estudiante ya tiene una inscripcion para esta agenda; utilice PUT");
        cupo.setCapacidad(validar(dto, agenda));
        validarHorario(agenda.id(), dto.getEstudianteId(), null);
        // Primero se atiende a quienes ya estaban esperando.
        promover(cupo, agenda.espacioId());
        var entidad = anterior == null ? InscripcionMapper.toEntity(dto) : anterior;
        entidad.setAgendaId(agenda.id());
        entidad.setEsperaManual(false);
        entidad.setEliminado(false); entidad.setFechaEliminacion(null);
        entidad.setEstado(dto.getEstado() == EstadoInscripcion.CANCELADO
            ? EstadoInscripcion.CANCELADO : EstadoInscripcion.EN_LISTA_ESPERA);
        entidad.setFechaEntradaEspera(entidad.getEstado() == EstadoInscripcion.EN_LISTA_ESPERA ? LocalDateTime.now() : null);
        entidad = repository.saveAndFlush(entidad);
        promover(cupo, agenda.espacioId());
        if (entidad.getEstado()==EstadoInscripcion.EN_LISTA_ESPERA)
            avisos.registrar(entidad,"Solicitud en lista de espera","Tu solicitud ingreso a la lista de espera. Consulta tu posicion actual en Inscripciones.");
        return respuesta(entidad);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public InscripcionDto actualizar(Long id, InscripcionDto dto) {
        id(id);
        Long eventoId = repository.eventoDe(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Inscripcion inexistente"));
        var cupo = bloquear(eventoId);
        // Refrescar tras adquirir el cerrojo evita estados leidos antes de otro escritor.
        var entidad = repository.findByIdAndEliminadoFalse(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Inscripcion inexistente"));
        if ((dto.getEventoId() != null && !entidad.getEventoId().equals(dto.getEventoId()))
            || !entidad.getEstudianteId().equals(dto.getEstudianteId()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Evento y estudiante no pueden cambiar; cree otra inscripcion");
        var estadoAnterior=entidad.getEstado();
        var agendaAnterior=entidad.getAgendaId();
        EstadoInscripcion destino = dto.getEstado() == null ? entidad.getEstado() : dto.getEstado();
        Long espacioValidado = null;
        if (dto.getEstado() != null) entidad.setEsperaManual(destino == EstadoInscripcion.EN_LISTA_ESPERA);
        if (destino == EstadoInscripcion.CANCELADO) {
            entidad.setEstado(destino); entidad.setFechaEntradaEspera(null);
        } else {
            dto.setEventoId(eventoId);
            Long agendaId = dto.getAgendaId() == null ? entidad.getAgendaId() : dto.getAgendaId();
            var agenda = validarAgenda(agendaId, eventoId);
            var existente = repository.findIncludingEliminadosByAgendaIdAndEstudianteId(agendaId, entidad.getEstudianteId());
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
        if (entidad.getEstado()==EstadoInscripcion.CANCELADO && estadoAnterior!=EstadoInscripcion.CANCELADO)
            avisos.registrar(entidad,"Inscripcion cancelada","Tu inscripcion fue cancelada.");
        else if (!Objects.equals(agendaAnterior,entidad.getAgendaId()))
            avisos.registrar(entidad,"Agenda de inscripcion actualizada","Tu inscripcion fue asignada a otra agenda. Consulta su horario actualizado.");
        return respuesta(entidad);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void eliminar(Long id) {
        id(id);
        Long eventoId = repository.eventoDe(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Inscripcion inexistente"));
        var cupo = bloquear(eventoId);
        var entidad = buscar(id);
        avisos.registrar(entidad,"Baja de inscripcion","Tu inscripcion fue dada de baja.");
        entidad.setEliminado(true); entidad.setFechaEliminacion(LocalDateTime.now());
        entidad.setFechaEntradaEspera(null);
        repository.saveAndFlush(entidad);
        promoverSiDisponible(cupo);
    }

    /** Reintenta colas antiguas y actualiza capacidad si se cambia el catalogo. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void conciliar(Long eventoId) {
        var cupo = bloquear(eventoId);
        var disponible = capacidad(eventoId);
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
        var agendaIds = repository.filtrar(cupo.getEventoId(), null, null, null, Pageable.unpaged())
            .stream().map(Inscripcion::getAgendaId).filter(Objects::nonNull).distinct().sorted().toList();
        for (var agendaId : agendaIds) promoverAgenda(cupo, espacioId, agendaId);
    }

    private void promoverAgenda(CupoEvento cupo, Long espacioId, Long agendaId) {
        var inscritos = repository.findByEventoIdAndAgendaIdAndEstadoAndEliminadoFalseOrderByFechaInscripcionAscIdAsc(
            cupo.getEventoId(), agendaId, EstadoInscripcion.INSCRITO);
        var ahora = LocalDateTime.now();
        for (int n = cupo.getCapacidad(); n < inscritos.size(); n++) {
            var i = inscritos.get(n);
            i.setEstado(EstadoInscripcion.EN_LISTA_ESPERA);
            i.setFechaEntradaEspera(ahora);
            avisos.registrar(i,"Cambio a lista de espera","El cupo de la agenda se redujo. Tu inscripcion paso a lista de espera.");
        }
        repository.flush();
        long ocupados = repository.countByEventoIdAndAgendaIdAndEstadoAndEliminadoFalse(cupo.getEventoId(), agendaId, EstadoInscripcion.INSCRITO);
        long libres = Math.max(0L, (long)cupo.getCapacidad() - ocupados);
        if (libres == 0) return;
        for (var i : repository.filtrar(cupo.getEventoId(), null, EstadoInscripcion.EN_LISTA_ESPERA, agendaId, Pageable.unpaged())) {
            if (libres == 0) break;
            if (i.isEsperaManual() || i.getAgendaId() == null) continue;
            var agenda = consultar("Agenda", () -> agendas.bloquear(i.getAgendaId()));
            if (!agenda.reservada() || !agenda.eventoId().equals(i.getEventoId())
                || !espacioId.equals(agenda.espacioId())) continue;
            if (conflictoHorario(agenda.id(), i.getEstudianteId(), i.getId())) continue;
            libres--;
            i.setEstado(EstadoInscripcion.INSCRITO);
            avisos.registrar(i,"Inscripcion confirmada","Tu lugar esta confirmado. Consulta la fecha y horario de tu agenda.");
            i.setFechaEntradaEspera(null);
        }
        repository.flush();
    }

    private InscripcionDto respuesta(Inscripcion entity) {
        var dto = InscripcionMapper.toDto(entity);
        if (entity.getEstado() == EstadoInscripcion.EN_LISTA_ESPERA && !Boolean.TRUE.equals(entity.getEliminado())) {
            var cola = repository.filtrar(entity.getEventoId(), null, EstadoInscripcion.EN_LISTA_ESPERA,
                entity.getAgendaId(), Pageable.unpaged()).stream()
                .filter(i -> Objects.equals(i.getAgendaId(), entity.getAgendaId())).toList();
            for (int n = 0; n < cola.size(); n++)
                if (Objects.equals(cola.get(n).getId(), entity.getId())) { dto.setPosicionEspera((long)n + 1); break; }
        }
        return dto;
    }

    private int validar(InscripcionDto dto, AgendaClient.Agenda agenda) {
        var disponible = capacidad(dto.getEventoId());
        if (!disponible.espacioId().equals(agenda.espacioId()))
            throw new ApiException(HttpStatus.CONFLICT, "El espacio de la agenda no coincide con el evento");
        var usuario = consultar("Usuarios", () -> usuarios.obtener(dto.getEstudianteId()));
        if (!Objects.equals(usuario.id(), dto.getEstudianteId()) || usuario.tipoUsuario() == null || usuario.activo() == null) throw contrato("Usuarios");
        if (!usuario.activo() || !usuario.esEstudiante())
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "El usuario debe estar activo y ser ESTUDIANTE o ESTUDIANTE_ORGANIZADOR");
        return disponible.capacidad();
    }

    private record Capacidad(Long espacioId, int capacidad) {}

    private Capacidad capacidad(Long eventoId) {
        var evento = consultar("Eventos", () -> eventos.obtener(eventoId));
        if (evento == null || !Objects.equals(evento.id(), eventoId) || evento.activo() == null
            || evento.estado() == null || evento.estado().isBlank() || evento.espacioId() == null || evento.espacioId() <= 0
            || evento.cupoMaximo() == null || evento.cupoMaximo() < 0) throw contrato("Eventos");
        if ("FINALIZADO".equals(evento.estado()))
            throw new ApiException(HttpStatus.CONFLICT, "El evento esta finalizado y no admite solicitudes ni promociones");
        if (!evento.activo()) throw new ApiException(HttpStatus.CONFLICT, "El evento no esta activo");
        var espacio = consultar("Espacios", () -> espacios.obtener(evento.espacioId()));
        if (!Objects.equals(espacio.id(), evento.espacioId()) || espacio.estado() == null || espacio.estatus() == null) throw contrato("Espacios");
        if (espacio.estatus() != 1 || !"DISPONIBLE".equalsIgnoreCase(espacio.estado()))
            throw new ApiException(HttpStatus.CONFLICT, "El espacio no esta disponible");
        return new Capacidad(espacio.id(), evento.cupoMaximo());
    }

    private AgendaClient.Agenda validarAgenda(Long agendaId, Long eventoId) {
        id(agendaId);
        var agenda = consultar("Agenda", () -> agendas.bloquear(agendaId));
        if (!agenda.reservada() || !agenda.eventoId().equals(eventoId))
            throw new ApiException(HttpStatus.CONFLICT, "La agenda no esta reservada para este evento");
        return agenda;
    }

    private void validarApertura(AgendaClient.Agenda agenda) {
        var ahora = LocalDateTime.now(java.time.ZoneId.of("America/Mexico_City"));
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
        var nuevas = consultar("Agenda", () -> agendas.sesiones(agendaId));
        if (nuevas.isEmpty()) return true;
        for (var actual : repository.filtrar(null, estudianteId, EstadoInscripcion.INSCRITO, null, Pageable.unpaged())) {
            if (Objects.equals(actual.getId(), excluir)) continue;
            // Una inscripción histórica requiere asignación explícita antes de comparar horarios.
            if (actual.getAgendaId() == null) return true;
            var ocupadas = consultar("Agenda", () -> agendas.sesiones(actual.getAgendaId()));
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
            T resultado = llamada.get(); if (resultado == null) throw contrato(servicio); return resultado;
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
}

