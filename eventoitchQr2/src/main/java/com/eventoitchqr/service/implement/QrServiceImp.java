package com.eventoitchqr.service.implement;
import java.util.Base64;
import java.util.List;
import com.eventoitchqr.dto.ValidarQrRequestDto;
import com.eventoitchqr.dto.CodigoQrRequestDto;
import com.eventoitchqr.dto.CodigoQrResumenDto;
import com.eventoitchqr.dto.CodigoQrDto;
import com.eventoitchqr.security.Identidad;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import com.eventoitchqr.client.AgendaClient;
import com.eventoitchqr.client.AsistenciaClient;
import com.eventoitchqr.client.ConsultaRemota;
import com.eventoitchqr.client.EventoClient;
import com.eventoitchqr.client.InscripcionClient;
import com.eventoitchqr.client.UsuarioClient;
import com.eventoitchqr.dto.CodigoQrGeneradoDto;
import com.eventoitchqr.dto.UsoQrDto;
import com.eventoitchqr.entity.CodigoQr;
import com.eventoitchqr.exception.ApiException;
import com.eventoitchqr.mapper.CodigoQrMapper;
import com.eventoitchqr.repository.CodigoQrRepository;
import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.dao.DataIntegrityViolationException;

@Service
    public class QrServiceImp implements com.eventoitchqr.service.QrService {
    private final CodigoQrRepository repository;
    private final InscripcionClient inscripciones;
    private final AgendaClient agenda;
    private final UsuarioClient usuarios;
    private final EventoClient eventos;
    private final AsistenciaClient asistencias;
    private final ConsultaRemota remoto;
    private final GeneradorQr generador;
    private final Validator validator;
    private final Clock clock;
    private final TransactionTemplate tx;
    public QrServiceImp(CodigoQrRepository repository, InscripcionClient inscripciones, AgendaClient agenda,
        UsuarioClient usuarios, EventoClient eventos, AsistenciaClient asistencias, ConsultaRemota remoto, GeneradorQr generador, Validator validator, Clock clock, PlatformTransactionManager manager) {
        this.repository = repository;
        this.inscripciones = inscripciones;
        this.agenda = agenda;
        this.usuarios = usuarios;
        this.eventos = eventos;
        this.asistencias = asistencias;
        this.remoto = remoto;
        this.generador = generador;
        this.validator = validator;
        this.clock = clock;
        this.tx = new TransactionTemplate(manager);
    }
    public List<CodigoQrDto> listar() { return repository.findAllByEliminadoFalseOrderByIdAsc().stream().map(CodigoQrMapper::toDto).toList(); }
    public List<CodigoQrDto> listarPorEvento(Long eventoId) {
        validarId(eventoId);
        return repository.findByEventoIdAndEliminadoFalseOrderByIdAsc(eventoId)
            .stream().map(CodigoQrMapper::toDto).toList();
    }
    public List<CodigoQrDto> listarPorAgenda(Long agendaId) {
        validarId(agendaId);
        return repository.findByAgendaIdAndEliminadoFalseOrderByIdAsc(agendaId)
            .stream().map(CodigoQrMapper::toDto).toList();
    }
    public List<CodigoQrResumenDto> buscar(Long eventoId, Long agendaId, LocalDate fechaEvento, Pageable pagina) {
        if (eventoId != null) validarId(eventoId);
        if (agendaId != null) validarId(agendaId);
        return repository.buscar(eventoId, agendaId, fechaEvento, pagina);
    }
    public CodigoQrDto obtener(Long id) { return CodigoQrMapper.toDto(buscar(id)); }

    @Transactional
        public CodigoQrGeneradoDto crear(CodigoQrRequestDto dto) {
        validar(dto);
        AgendaClient.Agenda seleccion = remoto.consultar("Agenda", () -> agenda.obtener(dto.getAgendaId()));
        if (!dto.getAgendaId().equals(seleccion.id()) || seleccion.eventoId() == null) throw remoto.contrato("Agenda");
        Long eventoId = seleccion.eventoId();
        if (dto.getEventoId() != null && !dto.getEventoId().equals(eventoId))
            throw new ApiException(HttpStatus.BAD_REQUEST,"El evento no corresponde a la agenda");
        validarDia(eventoId, dto.getAgendaId(), dto.getFechaEvento());
        if (repository.findByAgendaIdAndFechaEvento(dto.getAgendaId(), dto.getFechaEvento()).isPresent())
            throw new ApiException(HttpStatus.CONFLICT,"Ya existe QR para la agenda y dia; utilice PUT para regenerarlo");
        GeneradorQr.Generado g = generador.generar();
        CodigoQr q = nuevo(eventoId, dto.getAgendaId(), dto.getFechaEvento(), g);
        return new CodigoQrGeneradoDto(CodigoQrMapper.toDto(repository.saveAndFlush(q)), g.token());
    }
    /** Idempotente: Agenda puede reintentar la generacion despues de una caida. */
    public List<CodigoQrDto> generarEvento(Long eventoId) {
        validarId(eventoId);
        List<DiaAgenda> dias = sesiones(eventoId).stream()
            .map(s -> new DiaAgenda(s.agendaId(), s.fecha())).distinct().toList();
        if (dias.size() > 3660) throw new ApiException(HttpStatus.BAD_REQUEST,"Demasiadas sesiones para un evento");
        List<CodigoQrDto> resultado = new ArrayList<CodigoQrDto>();
        for (DiaAgenda dia:dias) {
            CodigoQr q;
            try {
                q = tx.execute(status -> repository.findByAgendaIdAndFechaEvento(dia.agendaId(), dia.fecha())
                    .orElseGet(() -> repository.saveAndFlush(nuevo(eventoId, dia.agendaId(), dia.fecha(), generador.generar()))));
            } catch (DataIntegrityViolationException carrera) {
                q = repository.findByAgendaIdAndFechaEvento(dia.agendaId(), dia.fecha()).orElseThrow(() -> carrera);
            }
            if (!Boolean.TRUE.equals(q.getEliminado()))resultado.add(CodigoQrMapper.toDto(q));
        }
        return resultado;
    }
    @Transactional
        public CodigoQrGeneradoDto actualizar(Long id, CodigoQrRequestDto dto) {
        validar(dto);
        CodigoQr q = bloquear(id);
        if (!Objects.equals(q.getAgendaId(), dto.getAgendaId()) || !q.getFechaEvento().equals(dto.getFechaEvento())
            || (dto.getEventoId() != null && !q.getEventoId().equals(dto.getEventoId())))
            throw new ApiException(HttpStatus.BAD_REQUEST,"La agenda y fecha del QR son inmutables");
        validarDia(q.getEventoId(), q.getAgendaId(), q.getFechaEvento());
        GeneradorQr.Generado g = generador.generar();
        q.setCodigoHash(g.hash());
        q.setQrImagenBase64Url(g.imagen());
        q.setFechaGeneracion(ahora());
        q.setEliminado(false);
        q.setFechaEliminacion(null);
        return new CodigoQrGeneradoDto(CodigoQrMapper.toDto(repository.saveAndFlush(q)), g.token());
    }
    @Transactional public void eliminar(Long id) {
        CodigoQr q = bloquear(id);
        visible(q);
        q.setEliminado(true);
        q.setFechaEliminacion(ahora());
        repository.saveAndFlush(q);
    }
    /** El QR es compartido; la unicidad del uso pertenece a la asistencia por alumno/dia. */
    @Transactional
        public UsoQrDto validarYUsar(ValidarQrRequestDto dto) {
        validar(dto);
        CodigoQr q = repository.bloquearPorHash(generador.hash(dto.getToken()))
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,"QR inexistente, revocado o token anterior"));
        visible(q);
        if (q.getAgendaId() == null) throw new ApiException(HttpStatus.GONE,"QR anterior sin agenda; genere uno para la agenda");
        LocalDateTime ahora = ahora();
        if (!ahora.isBefore(q.getFechaExpiracion())) throw new ApiException(HttpStatus.GONE,"QR de un dia expirado");
        if (!q.getFechaEvento().equals(ahora.toLocalDate())) throw new ApiException(HttpStatus.CONFLICT,"El QR corresponde a otro dia");
        List<AgendaClient.Sesion> programadas = validarDia(q.getEventoId(), q.getAgendaId(), q.getFechaEvento());
        if (!enHorario(programadas, ahora.toLocalTime())) throw new ApiException(HttpStatus.CONFLICT,"Fuera del horario de la sesion");
        UsuarioClient.Usuario u = remoto.consultar("Usuarios", () -> usuarios.obtener(dto.getEstudianteId()));
        if (!Objects.equals(u.id(), dto.getEstudianteId()) || u.tipoUsuario() == null || u.activo() == null) throw remoto.contrato("Usuarios");
        if (!u.activo() || !u.esParticipante()) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,"Se requiere participante activo");
        InscripcionClient.Inscripcion i = remoto.consultar("Inscripciones", () -> inscripciones.buscar(q.getEventoId(), dto.getEstudianteId(), q.getAgendaId()));
        if (i.id() == null || !Objects.equals(i.eventoId(), q.getEventoId()) || !Objects.equals(i.estudianteId(), dto.getEstudianteId()) || i.eliminado() == null || i.estado() == null)
            throw remoto.contrato("Inscripciones");
        if (i.eliminado() || !"INSCRITO".equals(i.estado()) || !q.getAgendaId().equals(i.agendaId())) throw new ApiException(HttpStatus.CONFLICT,"El alumno no tiene una inscripcion confirmada en esta agenda");
        // Consultar nuevamente el horario tras las llamadas remotas.
        List<AgendaClient.Sesion> vigentes = validarDia(q.getEventoId(), q.getAgendaId(), q.getFechaEvento());
        LocalDateTime comprobacion = ahora();
        if (!q.getFechaEvento().equals(comprobacion.toLocalDate()) || !enHorario(vigentes, comprobacion.toLocalTime()))
            throw new ApiException(HttpStatus.CONFLICT,"La sesion ya no esta vigente");
        List<AgendaClient.Sesion> seleccionadas = vigentes.stream().filter(s -> !comprobacion.toLocalTime().isBefore(s.horaInicio())
            && comprobacion.toLocalTime().isBefore(s.horaFin())).toList();
        if (seleccionadas.size() != 1) throw new ApiException(HttpStatus.CONFLICT,"Debe existir una sola sesion vigente para el escaneo");
        Long sesionId = seleccionadas.getFirst().id();
        if (sesionId == null) throw remoto.contrato("Agenda");
        AsistenciaClient.Respuesta r = remoto.consultar("Asistencia", () -> asistencias.registrar(new AsistenciaClient.Solicitud(i.id(), q.getEventoId(), dto.getEstudianteId(), q.getFechaEvento(),"QR", comprobacion, sesionId)));
        if (!Objects.equals(r.sesionId(), sesionId) || r.id() == null || !Objects.equals(r.inscripcionId(), i.id()) || !Objects.equals(r.eventoId(), q.getEventoId())
            || !Objects.equals(r.estudianteId(), dto.getEstudianteId()) || !Objects.equals(r.fechaEvento(), q.getFechaEvento())
            || !Boolean.TRUE.equals(r.asistio()) || r.registradaAhora() == null
            || r.fechaHoraEntrada() == null && (Boolean.TRUE.equals(r.registradaAhora())
            || !"MANUAL".equals(r.metodoValidacion()))) throw remoto.contrato("Asistencia");
        return new UsoQrDto(r.id(), r.inscripcionId(), r.eventoId(), r.estudianteId(), r.fechaEvento(), r.fechaHoraEntrada(), true, r.registradaAhora(), sesionId);
    }
    private List<AgendaClient.Sesion> sesiones(Long eventoId) {
        List<AgendaClient.Sesion> ss = remoto.consultar("Agenda", () -> agenda.sesiones(eventoId));
        for (AgendaClient.Sesion s:ss)if (s == null || s.agendaId() == null || !Objects.equals(s.eventoId(), eventoId) || s.fecha() == null || s.horaInicio() == null || s.horaFin() == null
            || !s.horaFin().isAfter(s.horaInicio()) || !"RESERVADO".equals(s.estadoDisponibilidad())) throw remoto.contrato("Agenda");
        return ss;
    }
    private List<AgendaClient.Sesion> validarDia(Long eventoId, Long agendaId, LocalDate dia) {
        EventoClient.Evento e = remoto.consultar("Eventos", () -> eventos.obtener(eventoId));
        if (!Objects.equals(e.id(), eventoId) || e.activo() == null) throw remoto.contrato("Eventos");
        if (!e.activo()) throw new ApiException(HttpStatus.CONFLICT,"Evento inactivo");
        List<AgendaClient.Sesion> ss = sesiones(eventoId).stream().filter(s -> agendaId.equals(s.agendaId()) && s.fecha().equals(dia)).toList();
        if (ss.isEmpty()) throw new ApiException(HttpStatus.CONFLICT,"No existe sesion reservada para el evento en esa fecha");
        return ss;
    }
    private boolean enHorario(List<AgendaClient.Sesion> ss, LocalTime hora) {
        return ss.stream().anyMatch(s -> !hora.isBefore(s.horaInicio()) && hora.isBefore(s.horaFin()));
    }
    private record DiaAgenda(Long agendaId, LocalDate fecha) {}

    private CodigoQr nuevo(Long eventoId, Long agendaId, LocalDate dia, GeneradorQr.Generado g) {
        return CodigoQr.builder().eventoId(eventoId).agendaId(agendaId).fechaEvento(dia).codigoHash(g.hash()).qrImagenBase64Url(g.imagen())
            .fechaGeneracion(ahora()).fechaExpiracion(dia.plusDays(1).atStartOfDay()).build();
    }
    public byte[] obtenerImagen(Long id) {
        String imagen = buscar(id).getQrImagenBase64Url();
        if (imagen == null || !imagen.startsWith(GeneradorQr.PREFIJO_IMAGEN)) throw new ApiException(HttpStatus.NOT_FOUND,"Imagen no disponible");
        return Base64.getDecoder().decode(imagen.substring(GeneradorQr.PREFIJO_IMAGEN.length()));
    }
    private CodigoQr buscar(Long id) { validarId(id);
        return repository.findByIdAndEliminadoFalse(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,"QR inexistente"));
    }
    private CodigoQr bloquear(Long id) { validarId(id);
        return repository.bloquearPorId(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,"QR inexistente"));
    }
    private void visible(CodigoQr q) { if (Boolean.TRUE.equals(q.getEliminado())) throw new ApiException(HttpStatus.NOT_FOUND,"QR revocado"); }
    private void validarId(Long id) { if (id == null || id <= 0) throw new ApiException(HttpStatus.BAD_REQUEST,"ID debe ser positivo"); }
    private <T>void validar(T dto) { if (dto == null || !validator.validate(dto).isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST,"Datos de QR invalidos"); }
    private LocalDateTime ahora() { return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS); }


    public boolean puedeGestionarEvento(Long eventoId) {
        if (Identidad.administrador()) { return true; }
        if (!Identidad.organizador() || eventoId == null) { return false; }
        try {
            return Identidad.usuarioId().equals(eventos.organizadorId(eventoId));
        } catch (feign.FeignException ex) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No fue posible comprobar el evento a cargo");
        }
    }

    public boolean puedeConsultarQrEvento(Long eventoId, Long agendaId) {
        return puedeConsultarQrEvento(eventoId, agendaId, new HashMap<>(), new HashMap<>());
    }

    private boolean puedeConsultarQrEvento(Long eventoId, Long agendaId, Map<Long, Boolean> propietarios, Map<Long, List<InscripcionClient.Inscripcion>> participaciones) {
        if (Identidad.administrador()) { return true; }
        if (eventoId != null && propietarios.computeIfAbsent(eventoId, this::puedeGestionarEvento)) { return true; }
        if (!(Identidad.rol("ESTUDIANTE") || Identidad.docente() || Identidad.rol("GENERAL_INVITADO")) || eventoId == null) { return false; }
        List<InscripcionClient.Inscripcion> filas = participaciones.computeIfAbsent(eventoId, this::consultarParticipacionesQr);
        return filas.stream().anyMatch(fila -> "INSCRITO".equals(fila.estado())
            && (agendaId == null || agendaId.equals(fila.agendaId())));
    }

    private List<InscripcionClient.Inscripcion> consultarParticipacionesQr(Long eventoId) {
        try {
            List<InscripcionClient.Inscripcion> filas = inscripciones.listarParticipacion(eventoId, Identidad.usuarioId());
            return filas == null ? List.of() : filas;
        } catch (feign.FeignException ex) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No fue posible comprobar la participacion");
        }
    }

    public boolean puedeConsultarQrAgenda(Long agendaId) {
        if (Identidad.administrador()) { return true; }
        if (agendaId == null) { return false; }
        try {
            AgendaClient.Agenda datos = agenda.obtener(agendaId);
            return datos != null && puedeConsultarQrEvento(datos.eventoId(), agendaId);
        } catch (feign.FeignException ex) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No fue posible comprobar la agenda");
        }
    }

    public boolean puedeAccederQr(Long id, boolean lectura) {
        if (Identidad.administrador()) { return true; }
        if (id == null) { return false; }
        return repository.findById(id).map(fila -> lectura
            ? puedeConsultarQrEvento(fila.getEventoId(), fila.getAgendaId())
            : puedeGestionarEvento(fila.getEventoId())).orElse(false);
    }

    public boolean puedeEscanearComo(Long estudianteId) {
        return Identidad.administrador() || Identidad.usuarioId().equals(estudianteId);
    }

    public void validarSolicitudCodigo(CodigoQrRequestDto dto) {
        if (Identidad.interno() || Identidad.administrador()) { return; }
        if (dto.getEventoId() == null || !puedeGestionarEvento(dto.getEventoId())) {
            throw new org.springframework.security.access.AccessDeniedException("Evento fuera del alcance del solicitante");
        }
    }

    public void validarSolicitanteQr(ValidarQrRequestDto dto) {
        if (Identidad.interno() || Identidad.administrador()) { return; }
        if (!Identidad.usuarioId().equals(dto.getEstudianteId())) {
            throw new org.springframework.security.access.AccessDeniedException("El escaneo debe corresponder al solicitante");
        }
    }

    public List<CodigoQrDto> filtrarCodigos(List<CodigoQrDto> filas) {
        if (Identidad.interno() || Identidad.administrador()) { return filas; }
        Map<Long, Boolean> propietarios = new HashMap<>();
        Map<Long, List<InscripcionClient.Inscripcion>> participaciones = new HashMap<>();
        return filas.stream().filter(fila -> puedeConsultarQrEvento(fila.getEventoId(), fila.getAgendaId(), propietarios, participaciones)).toList();
    }

    public List<CodigoQrResumenDto> filtrarResumenesQr(List<CodigoQrResumenDto> filas) {
        if (Identidad.interno() || Identidad.administrador()) { return filas; }
        Map<Long, Boolean> propietarios = new HashMap<>();
        Map<Long, List<InscripcionClient.Inscripcion>> participaciones = new HashMap<>();
        return filas.stream().filter(fila -> puedeConsultarQrEvento(fila.eventoId(), fila.agendaId(), propietarios, participaciones)).toList();
    }

}
