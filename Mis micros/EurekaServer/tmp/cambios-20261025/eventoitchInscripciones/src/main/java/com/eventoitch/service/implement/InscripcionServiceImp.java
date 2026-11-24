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
import feign.codec.DecodeException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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

    public InscripcionDto buscar(Long eventoId, Long estudianteId) {
        id(eventoId); id(estudianteId);
        return respuesta(repository.findByEventoIdAndEstudianteIdAndEliminadoFalse(eventoId, estudianteId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Inscripcion inexistente para evento y estudiante")));
    }

    public List<InscripcionDto> listar(Long eventoId, Long estudianteId, EstadoInscripcion estado) {
        if (eventoId != null) id(eventoId);
        if (estudianteId != null) id(estudianteId);
        return repository.filtrar(eventoId, estudianteId, estado).stream().map(this::respuesta).toList();
    }

    public InscripcionDto obtener(Long id) { return respuesta(buscar(id)); }

    private Inscripcion buscar(Long id) {
        id(id);
        return repository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Inscripcion inexistente"));
    }

    private CupoEvento bloquear(Long eventoId) {
        id(eventoId);
        cupos.asegurar(eventoId);
        return cupos.bloquear(eventoId);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public InscripcionDto crear(InscripcionDto dto) {
        var cupo = bloquear(dto.getEventoId());
        var anterior = repository.findIncludingEliminadosByEventoIdAndEstudianteId(dto.getEventoId(), dto.getEstudianteId()).orElse(null);
        if (anterior != null && !Boolean.TRUE.equals(anterior.getEliminado()))
            throw new ApiException(HttpStatus.CONFLICT, "El estudiante ya tiene una inscripcion para este evento; utilice PUT");
        cupo.setCapacidad(validar(dto));
        // Primero se atiende a quienes ya estaban esperando.
        promover(cupo);
        var entidad = anterior == null ? InscripcionMapper.toEntity(dto) : anterior;
        entidad.setEliminado(false); entidad.setFechaEliminacion(null);
        entidad.setEstado(dto.getEstado() == EstadoInscripcion.CANCELADO
            ? EstadoInscripcion.CANCELADO : EstadoInscripcion.EN_LISTA_ESPERA);
        entidad.setFechaEntradaEspera(entidad.getEstado() == EstadoInscripcion.EN_LISTA_ESPERA ? LocalDateTime.now() : null);
        entidad = repository.saveAndFlush(entidad);
        promover(cupo);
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
        if (!entidad.getEventoId().equals(dto.getEventoId()) || !entidad.getEstudianteId().equals(dto.getEstudianteId()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Evento y estudiante no pueden cambiar; cree otra inscripcion");
        EstadoInscripcion destino = dto.getEstado() == null ? entidad.getEstado() : dto.getEstado();
        if (destino == EstadoInscripcion.CANCELADO) {
            entidad.setEstado(destino); entidad.setFechaEntradaEspera(null);
        } else {
            cupo.setCapacidad(validar(dto));
            // Un PUT de INSCRITO sobre alguien en espera no permite saltarse la cola.
            if (entidad.getEstado() != EstadoInscripcion.INSCRITO) {
                if (entidad.getEstado() != EstadoInscripcion.EN_LISTA_ESPERA)
                    entidad.setFechaEntradaEspera(LocalDateTime.now());
                entidad.setEstado(EstadoInscripcion.EN_LISTA_ESPERA);
            }
        }
        repository.saveAndFlush(entidad);
        promover(cupo);
        return respuesta(entidad);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void eliminar(Long id) {
        id(id);
        Long eventoId = repository.eventoDe(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Inscripcion inexistente"));
        var cupo = bloquear(eventoId);
        var entidad = buscar(id);
        entidad.setEliminado(true); entidad.setFechaEliminacion(LocalDateTime.now());
        entidad.setFechaEntradaEspera(null);
        repository.saveAndFlush(entidad);
        promover(cupo);
    }

    /** Reintenta colas antiguas y actualiza capacidad si se cambia el catalogo. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void conciliar(Long eventoId) {
        var cupo = bloquear(eventoId);
        cupo.setCapacidad(capacidad(eventoId));
        promover(cupo);
    }

    private void promover(CupoEvento cupo) {
        if (cupo.getCapacidad() == null) return; // Colas anteriores: el conciliador obtiene capacidad.
        long ocupados = repository.countByEventoIdAndEstadoAndEliminadoFalse(cupo.getEventoId(), EstadoInscripcion.INSCRITO);
        long libres = Math.max(0L, (long)cupo.getCapacidad() - ocupados);
        if (libres == 0) return;
        for (var i : repository.cola(cupo.getEventoId())) {
            if (libres-- == 0) break;
            i.setEstado(EstadoInscripcion.INSCRITO);
            i.setFechaEntradaEspera(null);
        }
        repository.flush();
    }

    private InscripcionDto respuesta(Inscripcion entity) {
        var dto = InscripcionMapper.toDto(entity);
        if (entity.getEstado() == EstadoInscripcion.EN_LISTA_ESPERA && !Boolean.TRUE.equals(entity.getEliminado())) {
            var cola = repository.cola(entity.getEventoId());
            for (int n = 0; n < cola.size(); n++)
                if (Objects.equals(cola.get(n).getId(), entity.getId())) { dto.setPosicionEspera((long)n + 1); break; }
        }
        return dto;
    }

    private int validar(InscripcionDto dto) {
        int capacidad = capacidad(dto.getEventoId());
        var usuario = consultar("Usuarios", () -> usuarios.obtener(dto.getEstudianteId()));
        if (!Objects.equals(usuario.id(), dto.getEstudianteId()) || usuario.rol() == null || usuario.activo() == null) throw contrato("Usuarios");
        if (!usuario.activo() || !"ESTUDIANTE".equalsIgnoreCase(usuario.rol()))
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "El usuario debe estar activo y tener rol ESTUDIANTE");
        return capacidad;
    }

    private int capacidad(Long eventoId) {
        var evento = consultar("Eventos", () -> eventos.obtener(eventoId));
        if (!Objects.equals(evento.id(), eventoId) || evento.activo() == null || evento.espacioId() == null || evento.espacioId() <= 0) throw contrato("Eventos");
        if (!evento.activo()) throw new ApiException(HttpStatus.CONFLICT, "El evento no esta activo");
        var espacio = consultar("Espacios", () -> espacios.obtener(evento.espacioId()));
        if (!Objects.equals(espacio.id(), evento.espacioId()) || espacio.capacidad() == null || espacio.capacidad() < 0 || espacio.estado() == null || espacio.estatus() == null) throw contrato("Espacios");
        if (espacio.estatus() != 1 || !"DISPONIBLE".equalsIgnoreCase(espacio.estado()))
            throw new ApiException(HttpStatus.CONFLICT, "El espacio no esta disponible");
        return espacio.capacidad();
    }

    private void id(Long id) {
        if (id == null || id <= 0) throw new ApiException(HttpStatus.BAD_REQUEST, "IDs deben ser positivos");
    }
    private ApiException contrato(String servicio) { return new ApiException(HttpStatus.BAD_GATEWAY, "Respuesta incompleta o incompatible de " + servicio); }
    private <T> T consultar(String servicio, Supplier<T> llamada) {
        try {
            T resultado = llamada.get(); if (resultado == null) throw contrato(servicio); return resultado;
        } catch (DecodeException ex) { throw contrato(servicio);
        } catch (FeignException ex) {
            if (ex.status() == 404) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "El dato solicitado no existe en " + servicio);
            if (ex.status() == -1 || ex.status() == 503 || ex.status() == 504)
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Microservicio " + servicio + " no disponible o sin respuesta");
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Error al consultar " + servicio);
        }
    }
}

