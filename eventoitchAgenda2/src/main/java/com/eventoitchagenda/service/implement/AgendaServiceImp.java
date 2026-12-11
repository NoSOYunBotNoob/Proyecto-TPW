package com.eventoitchagenda.service.implement;
import java.util.HashMap;
import java.util.Map;
import com.eventoitchagenda.client.EventoApi;
import com.eventoitchagenda.dto.AgendaDto;
import com.eventoitchagenda.entity.AvisoAgenda;
import com.eventoitchagenda.entity.EvaluacionAgenda;
import com.eventoitchagenda.entity.SolicitudQr;
import com.eventoitchagenda.security.Identidad;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Objects;
import com.eventoitchagenda.client.ConsultaRemota;
import com.eventoitchagenda.client.EspacioApi;
import com.eventoitchagenda.client.EspacioClient;
import com.eventoitchagenda.client.EventoClient;
import com.eventoitchagenda.dto.AgendaFiltroDto;
import com.eventoitchagenda.dto.DisponibilidadDto;
import com.eventoitchagenda.dto.SesionAgendaDto;
import com.eventoitchagenda.dto.SesionAgendaRequestDto;
import com.eventoitchagenda.dto.TrasladoSedeRequest;
import com.eventoitchagenda.dto.TrasladoSedeResponse;
import com.eventoitchagenda.entity.Agenda;
import com.eventoitchagenda.entity.EstadoDisponibilidad;
import com.eventoitchagenda.entity.SesionAgenda;
import com.eventoitchagenda.exception.ApiException;
import com.eventoitchagenda.mapper.AgendaMapper;
import com.eventoitchagenda.repository.AgendaRepository;
import com.eventoitchagenda.repository.InscripcionesAgenda;
import com.eventoitchagenda.repository.SesionAgendaRepository;
import com.eventoitchagenda.repository.SolicitudQrRepository;
import com.eventoitchagenda.service.AgendaService;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
    public class AgendaServiceImp implements AgendaService {
    private static final List<EstadoDisponibilidad> OCUPAN =
        List.of(EstadoDisponibilidad.RESERVADO, EstadoDisponibilidad.BLOQUEADO);

    private final AgendaRepository repository;
    private final SesionAgendaRepository sesiones;
    private final SolicitudQrRepository solicitudes;
    private final com.eventoitchagenda.repository.InscripcionesAgenda inscripcionesAgenda;
    @org.springframework.beans.factory.annotation.Value("${app.agenda.max-dias:366}") private int maxDias;
    private final EventoClient eventos;
    private final EspacioClient espacios;
    private final ConsultaRemota remoto;
    private final Validator validator;
    private final AvisosAgenda avisos;
    private final SincronizadorEstadoEvento estadosEvento;
    private final EventoApi apiEventos;
    private final EspacioApi apiEspacios;

    public List<AgendaDto> listar(Long eventoId, Long espacioId, LocalDate fecha) {
        if (eventoId != null) validarId(eventoId, "eventoId");
        if (espacioId != null) validarId(espacioId, "espacioId");
        return repository.buscarVisibles(eventoId, espacioId, fecha).stream()
            .map(this::resumen).toList();
    }

    /** Los filtros se aplican a la misma sesion efectiva, no solo al rango base. */
    public List<AgendaDto> buscar(AgendaFiltroDto f) {
        if (f.getEventoId() != null) validarId(f.getEventoId(),"eventoId");
        if (f.getEspacioId() != null) validarId(f.getEspacioId(),"espacioId");
        if (f.getFecha() != null && (f.getFechaInicio() != null || f.getFechaFin() != null))
            throw new ApiException(HttpStatus.BAD_REQUEST,"Use fecha o fechaInicio/fechaFin, sin mezclarlas");
        LocalDate desde = f.getFecha() != null?f.getFecha():f.getFechaInicio();
        LocalDate hasta = f.getFecha() != null?f.getFecha():f.getFechaFin();
        if (desde != null && hasta != null && hasta.isBefore(desde))
            throw new ApiException(HttpStatus.BAD_REQUEST,"fechaFin debe ser igual o posterior a fechaInicio");
        if ((f.getHoraInicio() == null) != (f.getHoraFin() == null))
            throw new ApiException(HttpStatus.BAD_REQUEST,"El rango de horas requiere horaInicio y horaFin");
        if (f.getHora() != null && (f.getHoraInicio() != null || f.getHoraFin() != null))
            throw new ApiException(HttpStatus.BAD_REQUEST,"Use hora o horaInicio/horaFin, sin mezclarlas");
        if (f.getHoraInicio() != null) validarHorario(LocalDate.of(2000, 1, 1), f.getHoraInicio(), f.getHoraFin());
        if (f.getHora() != null && f.getHora().getNano() != 0)
            throw new ApiException(HttpStatus.BAD_REQUEST,"Las horas no admiten fracciones de segundo");
        java.util.Set<Long> eventosEncontrados = null, espaciosEncontrados = null;
        if (f.getNombreEvento() != null) {
            String nombre = nombre(f.getNombreEvento());
            var catalogo = remoto.consultar("Eventos", eventos::listar);
            eventosEncontrados = new java.util.HashSet<>();
            for (var e:catalogo) {
                if (e == null || e.id() == null || e.nombre() == null) throw remoto.contrato("Eventos");
                if (e.nombre().toLowerCase(java.util.Locale.ROOT).contains(nombre))eventosEncontrados.add(e.id());
            }
        }
        if (f.getNombreEspacio() != null) {
            String nombre = nombre(f.getNombreEspacio());
            var catalogo = remoto.consultar("Espacios", espacios::listar);
            espaciosEncontrados = new java.util.HashSet<>();
            for (var e:catalogo) {
                if (e == null || e.id() == null || e.nombre() == null) throw remoto.contrato("Espacios");
                if (e.nombre().toLowerCase(java.util.Locale.ROOT).contains(nombre))espaciosEncontrados.add(e.id());
            }
        }
        int page = f.getPage() == null ? 0 : f.getPage();
        Integer size = f.getSize();
        if (page < 0 || (size != null && (size < 1 || size > 100)))
            throw new ApiException(HttpStatus.BAD_REQUEST, "page debe ser >= 0 y size entre 1 y 100");
        Pageable pagina = f.getPage() == null && size == null
            ? Pageable.unpaged() : PageRequest.of(page, size == null ? 25 : size);
        if ((eventosEncontrados != null && eventosEncontrados.isEmpty())
            || (espaciosEncontrados != null && espaciosEncontrados.isEmpty())) return List.of();

        boolean conSesion = desde != null || hasta != null || f.getHora() != null
            || f.getHoraInicio() != null || f.getEstadoSesion() != null;
        var agendas = repository.filtrar(f.getEventoId(), f.getEspacioId(),
            eventosEncontrados == null, eventosEncontrados == null ? java.util.Set.of(0L) : eventosEncontrados,
            espaciosEncontrados == null, espaciosEncontrados == null ? java.util.Set.of(0L) : espaciosEncontrados,
            f.getPublicada(), f.getInscripcionAbierta(), LocalDateTime.now(ZoneId.of("America/Mexico_City")),
            f.getEstadoDisponibilidad(), f.getEstadoSesion(), conSesion, desde, hasta,
            f.getHora(), f.getHoraInicio(), f.getHoraFin(), pagina);
        if (agendas.isEmpty()) return List.of();
        var porAgenda = sesiones.findByAgendaIdInAndEliminadoFalseOrderByFechaOriginal(
            agendas.stream().map(Agenda::getId).toList()).stream()
            .collect(java.util.stream.Collectors.groupingBy(SesionAgenda::getAgendaId));
        return agendas.stream().map(a -> resumen(a, porAgenda.getOrDefault(a.getId(), List.of()))).toList();
    }
    private String nombre(String valor) {
        if (valor.isBlank() || valor.length() > 120)
            throw new ApiException(HttpStatus.BAD_REQUEST,"Nombre debe tener entre 1 y 120 caracteres");
        return valor.strip().toLowerCase(java.util.Locale.ROOT);
    }

    public AgendaDto obtener(Long id) {
        return resumen(buscar(id));
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
        public AgendaDto crear(AgendaDto dto) {
        validarDatos(dto);
        exigirSedeConfirmada(dto.getEventoId());
        EstadoDisponibilidad estado = dto.getEstadoDisponibilidad() == null
            ? EstadoDisponibilidad.RESERVADO : dto.getEstadoDisponibilidad();
        Long espacioId = consultarEventoActivo(dto.getEventoId()).espacioId();
        validarEspacioDisponible(espacioId);
        Agenda entity = AgendaMapper.toEntity(dto, espacioId);
        entity.setEstadoDisponibilidad(estado);
        validarConvocatoria(entity);
        entity = repository.saveAndFlush(entity);
        sincronizarSesiones(entity);
        solicitudes.save(new com.eventoitchagenda.entity.SolicitudQr(entity.getEventoId()));
        return resumen(entity);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
        public AgendaDto actualizar(Long id, AgendaDto dto) {
        validarDatos(dto);
        exigirSedeConfirmada(dto.getEventoId());
        Agenda entity = bloquearAgenda(id);
        if (!entity.getEventoId().equals(dto.getEventoId()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "El evento de una agenda no puede cambiar");
        // El cliente no elige el espacio: Eventos es su fuente de verdad.
        dto.setEspacioId(dto.getEstadoDisponibilidad() == EstadoDisponibilidad.CANCELADO
            ? entity.getEspacioId() : consultarEventoActivo(dto.getEventoId()).espacioId());
        if (esAmpliacion(entity, dto)) return ampliar(entity, dto);
        boolean cambioHorario = !Objects.equals(entity.getFechaInicio(), dto.getFechaInicio())
            || !Objects.equals(entity.getFechaFin(), dto.getFechaFin())
            || !Objects.equals(entity.getHoraInicio(), dto.getHoraInicio())
            || !Objects.equals(entity.getHoraFin(), dto.getHoraFin());
        boolean cambiarSesiones = !mismosDatos(entity, dto)
            || (dto.getEstadoDisponibilidad() != null && dto.getEstadoDisponibilidad() != entity.getEstadoDisponibilidad());
        if (!mismosDatos(entity, dto)) {
            if (sesiones.findByAgendaIdOrderByFechaOriginal(id).stream().anyMatch(this::iniciada))
                throw new ApiException(HttpStatus.CONFLICT, "El rango y horario historicos se conservan; modifique solo sesiones futuras");
            exigirSinInscripciones(entity);
        }
        if (dto.getPublicada() != null) entity.setPublicada(dto.getPublicada());
        if (dto.getInscripcionInicio() != null || dto.getInscripcionFin() != null) {
            entity.setInscripcionInicio(dto.getInscripcionInicio());
            entity.setInscripcionFin(dto.getInscripcionFin());
        }
        EstadoDisponibilidad estado = dto.getEstadoDisponibilidad() == null
            ? entity.getEstadoDisponibilidad() : dto.getEstadoDisponibilidad();

        if (estado == EstadoDisponibilidad.RESERVADO && entity.getEstadoDisponibilidad() != estado)
            exigirSinInscripciones(entity);

        // La cancelacion conserva las referencias y el horario historicos.
        // Asi puede liberar el espacio incluso si un servicio remoto esta caido.
        if (estado == EstadoDisponibilidad.CANCELADO) {
            if (!mismosDatos(entity, dto)) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Para cancelar conserve evento, espacio, fecha y horario originales");
            }
        } else {
            validarReferencias(dto);
        }

        if (estado == EstadoDisponibilidad.CANCELADO) {
            cerrarAgenda(entity);
            return resumen(entity);
        }
        entity.setEspacioId(dto.getEspacioId());
        entity.setFechaInicio(dto.getFechaInicio());
        entity.setFechaFin(dto.getFechaFin());
        entity.setHoraInicio(dto.getHoraInicio());
        entity.setHoraFin(dto.getHoraFin());
        entity.setEstadoDisponibilidad(estado);
        validarConvocatoria(entity);
        entity = repository.saveAndFlush(entity);
        if (cambiarSesiones) sincronizarSesiones(entity);
        solicitudes.save(new SolicitudQr(entity.getEventoId()));
        if (cambioHorario && estado == EstadoDisponibilidad.RESERVADO)
            estadosEvento.registrar(entity.getEventoId(),"REPROGRAMADO");
        return resumen(entity);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
        public void eliminar(Long id) {
        Agenda entity = bloquearAgenda(id);
        cerrarAgenda(entity);
        entity.setEliminado(true);
        entity.setFechaEliminacion(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
    }

    public DisponibilidadDto consultarDisponibilidad(Long espacioId, LocalDate fecha,
        LocalTime horaInicio, LocalTime horaFin) {
        validarId(espacioId, "espacioId");
        validarHorario(fecha, horaInicio, horaFin);
        EspacioClient.Espacio espacio = consultarEspacio(espacioId);
        boolean disponible = estaDisponible(espacio)
            && sesiones.contarTraslapes(espacioId, fecha, horaInicio, horaFin, null, OCUPAN) == 0;
        return new DisponibilidadDto(espacioId, fecha, horaInicio, horaFin, disponible);
    }

    private Agenda buscar(Long id) {
        validarId(id, "id");
        return repository.findByIdAndEliminadoFalse(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
            "Registro de agenda inexistente o eliminado"));
    }

    private Agenda bloquearAgenda(Long id) {
        validarId(id, "id");
        return repository.bloquear(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Agenda inexistente"));
    }

    private void exigirSinInscripciones(Agenda agenda) {
        if (remoto.consultar("Inscripciones", () -> inscripcionesAgenda.tieneActivas(agenda.getId())))
            throw new ApiException(HttpStatus.CONFLICT, "La agenda tiene inscripciones activas y su horario no puede cambiar");
    }

    private boolean esAmpliacion(Agenda agenda, AgendaDto dto) {
        return agenda.getEstadoDisponibilidad() == EstadoDisponibilidad.RESERVADO
            && (dto.getEstadoDisponibilidad() == null || dto.getEstadoDisponibilidad() == EstadoDisponibilidad.RESERVADO)
            && Objects.equals(agenda.getFechaInicio(), dto.getFechaInicio())
            && dto.getFechaFin().isAfter(agenda.getFechaFin());
    }

    /** Plan compartido con Inscripciones antes de comprobar los horarios de los alumnos. */
    public List<SesionAgendaRequestDto> preverAmpliacion(Long id, AgendaDto dto) {
        validarDatos(dto);
        Agenda agenda = buscar(id);
        if (!agenda.getEventoId().equals(dto.getEventoId()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "El evento de una agenda no puede cambiar");
        if (!esAmpliacion(agenda, dto)) return List.of();
        var nuevas = new java.util.ArrayList<SesionAgendaRequestDto>();
        for (var dia = agenda.getFechaFin().plusDays(1); !dia.isAfter(dto.getFechaFin()); dia = dia.plusDays(1)) {
            if (!dia.atTime(dto.getHoraInicio()).isAfter(LocalDateTime.now(ZoneId.of("America/Mexico_City"))))
                throw new ApiException(HttpStatus.CONFLICT, "Solo se pueden agregar sesiones futuras");
            nuevas.add(new SesionAgendaRequestDto(dia, dto.getHoraInicio(), dto.getHoraFin(), EstadoDisponibilidad.RESERVADO));
        }
        return nuevas;
    }

    private AgendaDto ampliar(Agenda agenda, AgendaDto dto) {
        var nuevas = preverAmpliacion(agenda.getId(), dto);
        if (!Objects.equals(agenda.getEspacioId(), dto.getEspacioId()))
            throw new ApiException(HttpStatus.CONFLICT, "El espacio del evento cambio; revise la programacion existente antes de ampliarla");
        validarEspacioDisponible(dto.getEspacioId());
        var originales = sesiones.findByAgendaIdOrderByFechaOriginal(agenda.getId());
        for (var nueva : nuevas) {
            if (originales.stream().anyMatch(s -> s.getFechaOriginal().equals(nueva.fecha())))
                throw new ApiException(HttpStatus.CONFLICT, "Ya existe una sesion historica para " + nueva.fecha());
            var sesion = new SesionAgenda();
            sesion.setAgendaId(agenda.getId());
            sesion.setEventoId(agenda.getEventoId());
            sesion.setEspacioId(dto.getEspacioId());
            sesion.setFechaOriginal(nueva.fecha());
            sesion.setFecha(nueva.fecha());
            sesion.setHoraInicio(nueva.horaInicio());
            sesion.setHoraFin(nueva.horaFin());
            sesion.setEstadoDisponibilidad(EstadoDisponibilidad.RESERVADO);
            sesiones.saveAndFlush(sesion);
            comprobarOcupacion(sesion);
            avisos.registrar(sesion, "Sin sesion", "Nueva sesion agregada a la agenda");
        }
        agenda.setFechaFin(dto.getFechaFin());
        agenda.setHoraInicio(dto.getHoraInicio());
        agenda.setHoraFin(dto.getHoraFin());
        if (dto.getPublicada() != null) agenda.setPublicada(dto.getPublicada());
        if (dto.getInscripcionInicio() != null || dto.getInscripcionFin() != null) {
            agenda.setInscripcionInicio(dto.getInscripcionInicio());
            agenda.setInscripcionFin(dto.getInscripcionFin());
        }
        validarConvocatoria(agenda);
        repository.saveAndFlush(agenda);
        solicitudes.save(new SolicitudQr(agenda.getEventoId()));
        estadosEvento.registrar(agenda.getEventoId(),"REPROGRAMADO");
        return resumen(agenda);
    }

    private void validarConvocatoria(Agenda agenda) {
        var inicio = agenda.getInscripcionInicio();
        var fin = agenda.getInscripcionFin();
        if (inicio == null && fin == null && !agenda.isPublicada()) return;
        if (inicio == null || fin == null || !inicio.isBefore(fin))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Indique un periodo de inscripcion con inicio anterior al fin");
    }

    private void validarDatos(AgendaDto dto) {
        if (dto == null) throw new ApiException(HttpStatus.BAD_REQUEST, "El cuerpo es obligatorio");
        var errores = validator.validate(dto);
        if (!errores.isEmpty()) {
            String mensaje = errores.stream()
                .map(e -> e.getPropertyPath() + ": " + e.getMessage()).sorted()
                .collect(java.util.stream.Collectors.joining("; "));
            throw new ApiException(HttpStatus.BAD_REQUEST, mensaje);
        }
        validarHorario(dto.getFechaInicio(), dto.getHoraInicio(), dto.getHoraFin());
        if (java.time.temporal.ChronoUnit.DAYS.between(dto.getFechaInicio(), dto.getFechaFin()) >= maxDias)
            throw new ApiException(HttpStatus.BAD_REQUEST,"El rango supera app.agenda.max-dias="+maxDias);
    }

    private void validarId(Long id, String campo) {
        if (id == null || id <= 0)
            throw new ApiException(HttpStatus.BAD_REQUEST, campo + " debe ser positivo");
    }

    private void validarHorario(LocalDate fecha, LocalTime inicio, LocalTime fin) {
        if (fecha == null || inicio == null || fin == null)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Fecha y horas son obligatorias");
        if (!fin.isAfter(inicio))
            throw new ApiException(HttpStatus.BAD_REQUEST,
            "horaFin debe ser posterior a horaInicio, dentro del mismo dia");
        if (inicio.getNano() != 0 || fin.getNano() != 0)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Las horas no admiten fracciones de segundo");
    }

    private void validarReferencias(AgendaDto dto) {
        EventoClient.Evento evento = consultarEventoActivo(dto.getEventoId());
        if (!evento.espacioId().equals(dto.getEspacioId()))
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
            "El espacio no corresponde al evento consultado");
        validarEspacioDisponible(evento.espacioId());
    }

    private EventoClient.Evento consultarEventoActivo(Long eventoId) {
        EventoClient.Evento evento = remoto.consultar("Eventos", () -> eventos.obtener(eventoId));
        if (!Objects.equals(evento.id(), eventoId) || evento.activo() == null
            || evento.espacioId() == null || evento.espacioId() <= 0) throw remoto.contrato("Eventos");
        if (!evento.activo())
            throw new ApiException(HttpStatus.CONFLICT, "El evento no esta activo");
        return evento;
    }

    private void validarEspacioDisponible(Long espacioId) {
        EspacioClient.Espacio espacio = consultarEspacio(espacioId);
        if (!estaDisponible(espacio))
            throw new ApiException(HttpStatus.CONFLICT, "El espacio esta inactivo o no disponible");
    }

    private EspacioClient.Espacio consultarEspacio(Long id) {
        EspacioClient.Espacio espacio = remoto.consultar("Espacios", () -> espacios.obtener(id));
        if (!Objects.equals(espacio.id(), id) || espacio.estado() == null || espacio.estatus() == null
            || (espacio.estatus() != 0 && espacio.estatus() != 1)
            || (!"DISPONIBLE".equalsIgnoreCase(espacio.estado())
            && !"MANTENIMIENTO".equalsIgnoreCase(espacio.estado())
            && !"NO_DISPONIBLE".equalsIgnoreCase(espacio.estado()))) throw remoto.contrato("Espacios");
        return espacio;
    }

    private boolean estaDisponible(EspacioClient.Espacio espacio) {
        return espacio.estatus() == 1 && "DISPONIBLE".equalsIgnoreCase(espacio.estado());
    }

    private boolean mismosDatos(Agenda entity, AgendaDto dto) {
        return Objects.equals(entity.getEventoId(), dto.getEventoId())
            && Objects.equals(entity.getEspacioId(), dto.getEspacioId())
            && Objects.equals(entity.getFechaInicio(), dto.getFechaInicio())
            && Objects.equals(entity.getFechaFin(), dto.getFechaFin())
            && Objects.equals(entity.getHoraInicio(), dto.getHoraInicio())
            && Objects.equals(entity.getHoraFin(), dto.getHoraFin());
    }

    public List<SesionAgendaDto> sesiones(Long agendaId) {
        buscar(agendaId);
        return sesiones.findByAgendaIdOrderByFechaOriginal(agendaId).stream().filter(s -> !s.isEliminado()).map(AgendaMapper::sesion).toList();
    }
    public List<SesionAgendaDto> historialSesiones(Long agendaId) {
        validarId(agendaId, "agendaId");
        if (!repository.existsById(agendaId))
            throw new ApiException(HttpStatus.NOT_FOUND, "Agenda inexistente");
        return sesiones.findByAgendaIdOrderByFechaOriginal(agendaId).stream()
            .filter(sesion -> !sesion.isEliminado()).map(AgendaMapper::sesion).toList();
    }

    private boolean iniciada(SesionAgenda sesion) {
        return !sesion.isEliminado()
            && sesion.getEstadoDisponibilidad() == EstadoDisponibilidad.RESERVADO
            && !sesion.getFecha().atTime(sesion.getHoraInicio())
            .isAfter(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
    }

    private void cerrarAgenda(Agenda agenda) {
        agenda.setPublicada(false);
        agenda.setEstadoDisponibilidad(EstadoDisponibilidad.CANCELADO);
        for (SesionAgenda sesion : sesiones.findByAgendaIdOrderByFechaOriginal(agenda.getId())) {
            if (!sesion.isEliminado() && !iniciada(sesion)) {
                if (sesion.getEstadoDisponibilidad() == EstadoDisponibilidad.CANCELADO) continue;
                String anterior = AvisosAgenda.describir(sesion);
                sesion.setEstadoDisponibilidad(EstadoDisponibilidad.CANCELADO);
                sesion.setModificada(true);
                sesiones.saveAndFlush(sesion);
                avisos.registrar(sesion, anterior,"Cancelacion de la programacion");
            }
        }
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
        public void cancelarPorEvento(Long eventoId) {
        validarId(eventoId, "eventoId");
        repository.bloquearPorEvento(eventoId).forEach(this::cerrarAgenda);
        estadosEvento.registrar(eventoId,"CANCELADO");
    }

    private void exigirSedeConfirmada(Long eventoId) {
        if (estadosEvento.tieneTrasladoPendiente(eventoId))
            throw new ApiException(HttpStatus.CONFLICT,"Hay un traslado de sede pendiente de confirmacion en Eventos");
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
        public TrasladoSedeResponse trasladarSede(Long eventoId, TrasladoSedeRequest dto, long confirmados) {
        validarId(eventoId,"eventoId");
        if (dto == null || !validator.validate(dto).isEmpty() || confirmados < 0)
            throw new ApiException(HttpStatus.BAD_REQUEST,"Espacio, motivo o cantidad de confirmados invalidos");
        var evento = remoto.consultar("Eventos", () -> apiEventos.obtener(eventoId));
        if (!eventoId.equals(evento.id()) || evento.estatus() == null || evento.estado() == null
            || evento.espacioId() == null || evento.cupoMaximo() == null || evento.cupoMaximo() <= 0)
            throw remoto.contrato("Eventos");
        if (!evento.estatus() || java.util.Set.of("CANCELADO","FINALIZADO").contains(evento.estado()))
            throw new ApiException(HttpStatus.CONFLICT,"El evento cerrado no admite un traslado de sede");
        var espacio = remoto.consultar("Espacios", () -> apiEspacios.obtener(dto.espacioId()));
        if (!dto.espacioId().equals(espacio.id()) || espacio.estatus() == null || espacio.estado() == null
            || espacio.capacidad() == null || espacio.capacidad() < 0 || espacio.esAlAireLibre() == null)
            throw remoto.contrato("Espacios");
        if (!espacio.estatus() || !"DISPONIBLE".equals(espacio.estado()))
            throw new ApiException(HttpStatus.CONFLICT,"La nueva sede esta inactiva o no disponible");
        if (evento.cupoMaximo()>espacio.capacidad() || confirmados>espacio.capacidad())
            throw new ApiException(HttpStatus.CONFLICT,"La nueva sede no admite el cupo y los inscritos confirmados");

        var agendas = repository.bloquearPorEvento(eventoId).stream()
            .filter(a -> a.getEstadoDisponibilidad() != EstadoDisponibilidad.CANCELADO).toList();
        if (agendas.isEmpty())
            throw new ApiException(HttpStatus.CONFLICT,"El evento no tiene programacion activa para trasladar");
        if (estadosEvento.tienePendientes(eventoId))
            throw new ApiException(HttpStatus.CONFLICT,"Espere la confirmacion pendiente de Eventos antes de trasladar la sede");
        var ahora = LocalDateTime.now(ZoneId.of("America/Mexico_City"));
        var futuras = sesiones.findByAgendaIdInAndEliminadoFalseOrderByFechaOriginal(
            agendas.stream().map(Agenda::getId).toList()).stream()
            .filter(s -> s.getEstadoDisponibilidad() != EstadoDisponibilidad.CANCELADO
            && s.getFecha().atTime(s.getHoraInicio()).isAfter(ahora)).toList();
        if (futuras.isEmpty())
            throw new ApiException(HttpStatus.CONFLICT,"No hay sesiones futuras para trasladar; se conserva el historial");

        var mover = futuras.stream().filter(s -> !dto.espacioId().equals(s.getEspacioId())).toList();
        if (mover.isEmpty() && dto.espacioId().equals(evento.espacioId())
            && agendas.stream().filter(a -> futuras.stream().anyMatch(s -> s.getAgendaId().equals(a.getId())))
            .allMatch(a -> dto.espacioId().equals(a.getEspacioId())))
            return new TrasladoSedeResponse(eventoId, dto.espacioId(), 0,"CONFIRMADA");
        var anteriores = new java.util.HashMap<Long, String>();
        for (var sesion:mover) {
            anteriores.put(sesion.getId(), AvisosAgenda.describir(sesion));
            sesion.setEspacioId(dto.espacioId());
            sesion.setModificada(true);
            // La evaluacion previa pertenece al recinto anterior; la revision invalida su uso.
            sesion.setConsultaClimaId(null);
        }
        for (var agenda:agendas) {
            if (futuras.stream().anyMatch(s -> s.getAgendaId().equals(agenda.getId())))
                agenda.setEspacioId(dto.espacioId());
        }
        repository.saveAllAndFlush(agendas);
        sesiones.saveAllAndFlush(mover);
        // Se comprueba el plan completo ya visible en esta transaccion: un conflicto revierte todo.
        futuras.forEach(this::comprobarOcupacion);
        for (var sesion:mover)
            avisos.registrarTraslado(sesion, anteriores.get(sesion.getId()), dto.motivo());
        estadosEvento.registrarSede(eventoId, dto.espacioId(), evento.espacioId());
        return new TrasladoSedeResponse(eventoId, dto.espacioId(), mover.size(),"SOLICITADA");
    }

    public List<SesionAgendaDto> sesionesEvento(Long eventoId, LocalDate fecha) {
        validarId(eventoId,"eventoId");
        return sesiones.reservadas(eventoId).stream().filter(s -> fecha == null || fecha.equals(s.getFecha())).map(AgendaMapper::sesion).toList();
    }
    @Transactional(isolation = Isolation.SERIALIZABLE)
        public SesionAgendaDto reprogramar(Long agendaId, LocalDate original, SesionAgendaRequestDto dto) {
        return reprogramarVerificada(agendaId, original, dto, false);
    }
    @Transactional(isolation = Isolation.SERIALIZABLE)
        public SesionAgendaDto reprogramarVerificada(Long agendaId, LocalDate original, SesionAgendaRequestDto dto, boolean sinInscripciones) {
        Agenda agenda = bloquearAgenda(agendaId);
        if (agenda.getEstadoDisponibilidad() == EstadoDisponibilidad.CANCELADO) throw new ApiException(HttpStatus.CONFLICT,"Reactive la agenda antes de modificar sesiones");
        if (dto == null || !validator.validate(dto).isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST,"Fecha y horario de sesion invalidos");
        SesionAgenda sesion = buscarSesion(agendaId, original);
        if (dto.revisionEsperada() != null && !dto.revisionEsperada().equals(sesion.getRevision()))
            throw new ApiException(HttpStatus.CONFLICT,"La sesion cambio despues de la evaluacion");
        boolean mismo = Objects.equals(sesion.getFecha(), dto.fecha())
            && Objects.equals(sesion.getHoraInicio(), dto.horaInicio())
            && Objects.equals(sesion.getHoraFin(), dto.horaFin())
            && sesion.getEstadoDisponibilidad() == (dto.estadoDisponibilidad() == null
            ? EstadoDisponibilidad.RESERVADO : dto.estadoDisponibilidad());
        if (mismo) return AgendaMapper.sesion(sesion);
        boolean cambioHorario = !Objects.equals(sesion.getFecha(), dto.fecha())
            || !Objects.equals(sesion.getHoraInicio(), dto.horaInicio())
            || !Objects.equals(sesion.getHoraFin(), dto.horaFin());
        String anterior = AvisosAgenda.describir(sesion);
        if (!mismo && iniciada(sesion) && !sinInscripciones)
            throw new ApiException(HttpStatus.CONFLICT, "Una sesion iniciada con historial de inscripciones conserva su fecha, horario y estado");
        if (!mismo && !dto.fecha().atTime(dto.horaInicio()).isAfter(LocalDateTime.now(ZoneId.of("America/Mexico_City"))))
            throw new ApiException(HttpStatus.CONFLICT, "La nueva fecha debe ser futura");
        sesion.setFecha(dto.fecha());
        sesion.setHoraInicio(dto.horaInicio());
        sesion.setHoraFin(dto.horaFin());
        sesion.setEstadoDisponibilidad(dto.estadoDisponibilidad() == null?EstadoDisponibilidad.RESERVADO:dto.estadoDisponibilidad());
        sesion.setModificada(true);
        sesion.setConsultaClimaId(dto.consultaClimaId());
        sesiones.saveAndFlush(sesion);
        comprobarOcupacion(sesion);
        avisos.registrar(sesion, anterior, dto.motivo());
        solicitudes.save(new SolicitudQr(agenda.getEventoId()));
        if (cambioHorario && sesion.getEstadoDisponibilidad() == EstadoDisponibilidad.RESERVADO)
            estadosEvento.registrar(agenda.getEventoId(),"REPROGRAMADO");
        return AgendaMapper.sesion(sesion);
    }
    @Transactional(isolation = Isolation.SERIALIZABLE)
        public void cancelarSesion(Long agendaId, LocalDate original) {
        Agenda agenda = bloquearAgenda(agendaId);
        var sesion = buscarSesion(agendaId, original);
        if (iniciada(sesion) && sesion.getEstadoDisponibilidad() != EstadoDisponibilidad.CANCELADO)
            throw new ApiException(HttpStatus.CONFLICT, "Una sesion iniciada conserva su historial");
        if (sesion.getEstadoDisponibilidad() == EstadoDisponibilidad.CANCELADO) return;
        String anterior = AvisosAgenda.describir(sesion);
        sesion.setEstadoDisponibilidad(EstadoDisponibilidad.CANCELADO);
        sesion.setModificada(true);
        sesiones.saveAndFlush(sesion);
        avisos.registrar(sesion, anterior,"Cancelacion definitiva de la sesion");
        solicitudes.save(new SolicitudQr(agenda.getEventoId()));
    }
    private SesionAgenda buscarSesion(Long agendaId, LocalDate original) {
        return sesiones.findByAgendaIdOrderByFechaOriginal(agendaId).stream()
            .filter(s -> !s.isEliminado() && s.getFechaOriginal().equals(original)).findFirst()
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,"Sesion original inexistente"));
    }
    private AgendaDto resumen(Agenda entity) {
        return resumen(entity, sesiones.findByAgendaIdOrderByFechaOriginal(entity.getId()).stream()
            .filter(s -> !s.isEliminado()).toList());
    }

    private AgendaDto resumen(Agenda entity, List<SesionAgenda> sesionesVisibles) {
        AgendaDto dto = AgendaMapper.toDto(entity);
        dto.setSesiones(sesionesVisibles.stream().map(AgendaMapper::sesion).toList());
        if (entity.getEstadoDisponibilidad() == EstadoDisponibilidad.RESERVADO && !Boolean.TRUE.equals(entity.getEliminado())) {
            var fechas = dto.getSesiones().stream().filter(s -> s.estadoDisponibilidad() == EstadoDisponibilidad.RESERVADO).map(SesionAgendaDto::fecha).sorted().toList();
            if (!fechas.isEmpty()) { dto.setFechaInicioEfectiva(fechas.getFirst());
                dto.setFechaFinEfectiva(fechas.getLast());
            }
        }
        return dto;
    }
    private void comprobarOcupacion(SesionAgenda s) {
        if (!s.isEliminado() && OCUPAN.contains(s.getEstadoDisponibilidad()) && sesiones.contarTraslapes(s.getEspacioId(), s.getFecha(), s.getHoraInicio(), s.getHoraFin(), s.getId(), OCUPAN) > 0)
            throw new ApiException(HttpStatus.CONFLICT,"El espacio esta reservado o bloqueado en "+s.getFecha());
    }
    private void sincronizarSesiones(Agenda agenda) {
        var todas = sesiones.findByAgendaIdOrderByFechaOriginal(agenda.getId());
        var anteriores = new java.util.HashMap<Long, String>();
        todas.forEach(s -> anteriores.put(s.getId(), AvisosAgenda.describir(s)+" eliminado="+s.isEliminado()));
        var mapa = new java.util.HashMap<LocalDate, SesionAgenda>();
        todas.forEach(s -> mapa.put(s.getFechaOriginal(), s));
        for (var s:todas)s.setEliminado(true);
        for (LocalDate dia = agenda.getFechaInicio();!dia.isAfter(agenda.getFechaFin());dia = dia.plusDays(1)) {
            var s = mapa.get(dia);
            if (s == null) { s = new SesionAgenda();
                s.setAgendaId(agenda.getId());
                s.setFechaOriginal(dia);
                todas.add(s);
            }
            s.setEventoId(agenda.getEventoId());
            s.setEspacioId(agenda.getEspacioId());
            s.setEliminado(Boolean.TRUE.equals(agenda.getEliminado()));
            if (!s.isModificada()) {
                s.setFecha(dia);
                s.setHoraInicio(agenda.getHoraInicio());
                s.setHoraFin(agenda.getHoraFin());
                s.setEstadoDisponibilidad(agenda.getEstadoDisponibilidad());
            }
        }
        sesiones.saveAllAndFlush(todas);
        for (var s : todas) {
            String anterior = anteriores.get(s.getId());
            if (anterior != null && !anterior.equals(AvisosAgenda.describir(s)+" eliminado="+s.isEliminado()))
                avisos.registrar(s, anterior,"Actualizacion general de la agenda");
        }
        if (OCUPAN.contains(agenda.getEstadoDisponibilidad()))todas.forEach(this::comprobarOcupacion);
    }
    /** Convierte las filas antiguas de fecha unica sin consultar servicios externos. */
    @Transactional(isolation = Isolation.SERIALIZABLE)
        public void migrarSesiones() {
        for (var agenda:repository.findAll()) {
            if (sesiones.findByAgendaIdOrderByFechaOriginal(agenda.getId()).isEmpty()) {
                sincronizarSesiones(agenda);
                solicitudes.save(new SolicitudQr(agenda.getEventoId()));
            }
        }
    }


    public boolean puedeGestionarEvento(Long eventoId) {
        if (Identidad.administrador()) { return true; }
        if (!Identidad.organizador() || eventoId == null) { return false; }
        try {
            EventoApi.AccesoEvento evento = apiEventos.accesoEvento(eventoId);
            return evento != null && Identidad.usuarioId().equals(evento.organizadorId());
        } catch (feign.FeignException.NotFound ex) {
            return false;
        } catch (feign.FeignException ex) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No fue posible comprobar el evento a cargo");
        }
    }

    public boolean puedeGestionarAgenda(Long id) {
        if (Identidad.administrador()) { return true; }
        return id != null && repository.findById(id).map(fila -> puedeGestionarEvento(fila.getEventoId())).orElse(false);
    }

    public boolean puedeGestionarSesion(Long id) {
        if (Identidad.administrador() || Identidad.organizador()) { return true; }
        return id != null && sesiones.findById(id).map(fila -> puedeGestionarEvento(fila.getEventoId())).orElse(false);
    }

    public void validarSolicitudAgenda(AgendaDto dto, boolean alta) {
        if (Identidad.interno() || Identidad.administrador()) { return; }
        if ((alta && dto.getEventoId() == null)
            || dto.getEventoId() != null && !puedeGestionarEvento(dto.getEventoId())) {
            throw new org.springframework.security.access.AccessDeniedException("Evento fuera del alcance del solicitante");
        }
    }

    public List<SolicitudQr> filtrarSolicitudesQr(List<SolicitudQr> filas) {
        if (Identidad.interno() || Identidad.administrador()) { return filas; }
        Map<Long, Boolean> eventosPermitidos = new HashMap<>();
        return filas.stream().filter(fila -> fila.getEventoId() != null
            && eventosPermitidos.computeIfAbsent(fila.getEventoId(), this::puedeGestionarEvento)).toList();
    }

    public List<EvaluacionAgenda> filtrarEvaluacionesAgenda(List<EvaluacionAgenda> filas) {
        if (Identidad.interno() || Identidad.administrador() || Identidad.organizador()) { return filas; }
        Map<Long, Boolean> eventosPermitidos = new HashMap<>();
        return filas.stream().filter(fila -> fila.sesionId != null && sesiones.findById(fila.sesionId)
            .map(sesion -> eventosPermitidos.computeIfAbsent(sesion.getEventoId(), this::puedeGestionarEvento)).orElse(false)).toList();
    }

    public List<AvisoAgenda> filtrarAvisosAgenda(List<AvisoAgenda> filas) {
        if (Identidad.interno() || Identidad.administrador() || Identidad.organizador()) { return filas; }
        Map<Long, Boolean> eventosPermitidos = new HashMap<>();
        return filas.stream().filter(fila -> fila.eventoId != null
            ? eventosPermitidos.computeIfAbsent(fila.eventoId, this::puedeGestionarEvento)
            : fila.sesionId != null && puedeGestionarSesion(fila.sesionId)).toList();
    }

}
