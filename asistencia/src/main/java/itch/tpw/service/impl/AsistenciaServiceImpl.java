package itch.tpw.service.impl;
import java.util.HexFormat;
import itch.tpw.client.EventoClient;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import itch.tpw.dto.AsistenciaDto;
import itch.tpw.security.Identidad;

import feign.FeignException;
import itch.tpw.client.AgendaClient;
import itch.tpw.client.InscripcionClient;
import itch.tpw.dto.ConteoAsistenciaDto;
import itch.tpw.dto.InscripcionClienteDto;
import itch.tpw.dto.ResumenAsistenciaDto;
import itch.tpw.entity.Asistencia;
import itch.tpw.entity.CorreccionAsistencia;
import itch.tpw.entity.MetodoValidacion;
import itch.tpw.mapper.AsistenciaMapper;
import itch.tpw.repository.AsistenciaRepository;
import itch.tpw.repository.CorreccionAsistenciaRepository;
import itch.tpw.service.AsistenciaService;
import itch.tpw.util.FeignErrores;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
    public class AsistenciaServiceImpl implements AsistenciaService {
    private final EventoClient eventosAcceso;
    private final AsistenciaRepository asistenciaRepository;
    private final InscripcionClient inscripcionClient;
    private final AgendaClient agendaClient;
    private final CorreccionAsistenciaRepository correcciones;

    @Override
    @Transactional
        public AsistenciaDto createAsistencia(AsistenciaDto dto) {
        if (dto.getIdInscripcion() == null || dto.getIdEvento() == null || dto.getIdEstudiante() == null)
            throw error(HttpStatus.BAD_REQUEST,"Inscripcion, evento y estudiante son obligatorios");
        InscripcionClienteDto inscripcion = consultarInscripcion(dto.getIdInscripcion());
        if (!"INSCRITO".equals(inscripcion.getEstado()) || inscripcion.getAgendaId() == null)
            throw error(HttpStatus.CONFLICT,"La inscripcion debe estar confirmada en una agenda");
        if (!dto.getIdEvento().equals(inscripcion.getIdEvento()) || !dto.getIdEstudiante().equals(inscripcion.getIdEstudiante()))
            throw error(HttpStatus.BAD_REQUEST,"La inscripcion no corresponde al alumno y evento");

        boolean porQr = dto.getMetodoValidacion() == MetodoValidacion.QR;
        boolean asistio = porQr || !Boolean.FALSE.equals(dto.getAsistio());
        LocalDateTime instanteRegistro = ahora();
        List<AgendaClient.Sesion> sesiones = consultarSesiones(inscripcion.getAgendaId());
        boolean manualPorSesion = !porQr && dto.getSesionId() != null;
        AgendaClient.Sesion seleccionManual = manualPorSesion ? sesiones.stream()
            .filter(s -> dto.getSesionId().equals(s.id()) && inscripcion.getAgendaId().equals(s.agendaId())
            && dto.getIdEvento().equals(s.eventoId()))
            .findFirst().orElseThrow(() -> error(HttpStatus.CONFLICT,"La sesion no pertenece a la agenda del participante")) : null;
        if (seleccionManual != null && dto.getFechaAsistencia() != null && !seleccionManual.fecha().equals(dto.getFechaAsistencia()))
            throw error(HttpStatus.BAD_REQUEST,"La fecha no corresponde a la sesion indicada");
        LocalDateTime entrada = asistio ? (manualPorSesion ? dto.getFechaHoraEntrada()
            : dto.getFechaHoraEntrada() == null ? instanteRegistro : dto.getFechaHoraEntrada()) : null;
        LocalDate fecha = manualPorSesion ? seleccionManual.fecha() : dto.getFechaAsistencia() == null
            ? (entrada == null ? instanteRegistro.toLocalDate() : entrada.toLocalDate()) : dto.getFechaAsistencia();
        List<AgendaClient.Sesion> candidatas = sesiones.stream()
            .filter(s -> inscripcion.getAgendaId().equals(s.agendaId()) && dto.getIdEvento().equals(s.eventoId()))
            .filter(s -> "RESERVADO".equals(s.estadoDisponibilidad()) && fecha.equals(s.fecha()))
            .filter(s -> dto.getSesionId() == null || dto.getSesionId().equals(s.id()))
            .filter(s -> !asistio || manualPorSesion && entrada == null || entradaValida(s, entrada))
            .toList();
        if (candidatas.size() != 1)
            throw error(HttpStatus.CONFLICT,"Indique una sesion reservada unica para la fecha y hora de entrada");
        AgendaClient.Sesion sesion = candidatas.getFirst();
        if (sesion.id() == null) throw error(HttpStatus.BAD_GATEWAY,"Agenda no devolvio el identificador de sesion");
        if (porQr) {
            List<AgendaClient.Sesion> vigentes = consultarVigentes(dto.getIdEvento(), fecha);
            if (!fecha.equals(ahora().toLocalDate()) || !entradaValida(sesion, ahora())
                || vigentes.stream().noneMatch(s -> sesion.id().equals(s.id())))
                throw error(HttpStatus.CONFLICT,"La sesion del QR ya no esta vigente");
        } else if (sesion.fecha().atTime(sesion.horaInicio()).isAfter(instanteRegistro)
            || (entrada != null && entrada.isAfter(instanteRegistro))) {
            throw error(HttpStatus.CONFLICT,"No se registra asistencia futura");
        }

        Asistencia asistencia = asistenciaRepository.findBySesionIdAndIdEstudiante(sesion.id(), dto.getIdEstudiante()).orElse(null);
        if (asistencia == null) {
            List<Asistencia> historicas = asistenciaRepository.findByIdEventoAndIdEstudianteAndSesionIdIsNull(dto.getIdEvento(), dto.getIdEstudiante());
            List<Asistencia> posibles = historicas.stream().filter(a -> {
                List<AgendaClient.Sesion> coincidencias = coincidenciasHistoricas(a, sesiones);
                return coincidencias.size() == 1 && sesion.id().equals(coincidencias.getFirst().id());
            }).toList();
            if (posibles.size() > 1) throw error(HttpStatus.CONFLICT,"Hay asistencias historicas duplicadas que requieren revision");
            if (!posibles.isEmpty()) asistencia = posibles.getFirst();
        }
        if (asistencia != null && Integer.valueOf(1).equals(asistencia.getEstatus())
            && Boolean.TRUE.equals(asistencia.getAsistio())
            && dto.getIdInscripcion().equals(asistencia.getIdInscripcion())) {
            asistencia.setSesionId(sesion.id());
            asistenciaRepository.saveAndFlush(asistencia);
            AsistenciaDto existente = AsistenciaMapper.mapToAsistenciaDto(asistencia);
            existente.setRegistradaAhora(false);
            return existente;
        }
        if (asistencia != null && (!dto.getIdInscripcion().equals(asistencia.getIdInscripcion())
            || (Integer.valueOf(1).equals(asistencia.getEstatus()) && (!porQr || Boolean.TRUE.equals(asistencia.getAsistio())))))
            throw error(HttpStatus.CONFLICT,"La sesion ya tiene asistencia registrada");
        if (asistencia == null) {
            asistencia = AsistenciaMapper.mapToAsistencia(dto);
            asistencia.setId(null);
        }
        asistencia.setSesionId(sesion.id());
        asistencia.setFechaAsistencia(fecha);
        asistencia.setFechaHoraEntrada(entrada);
        asistencia.setMetodoValidacion(dto.getMetodoValidacion() == null ? MetodoValidacion.MANUAL : dto.getMetodoValidacion());
        if (asistencia.getFechaRegistro() == null) {
            asistencia.setFechaRegistro(instanteRegistro);
            asistencia.setRegistradoPor(Identidad.interno() ? null : Identidad.usuarioId());
        }
        asistencia.setAsistio(asistio);
        asistencia.setEstatus(1);
        try {
            AsistenciaDto respuesta = AsistenciaMapper.mapToAsistenciaDto(asistenciaRepository.saveAndFlush(asistencia));
            respuesta.setRegistradaAhora(true);
            return respuesta;
        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof org.hibernate.exception.ConstraintViolationException c
                && c.getConstraintName() != null && c.getConstraintName().contains("uk_asistencia_sesion_estudiante"))
                throw error(HttpStatus.CONFLICT,"La sesion ya tiene asistencia registrada");
            throw ex;
        }
    }

    private List<AgendaClient.Sesion> coincidenciasHistoricas(Asistencia asistencia, List<AgendaClient.Sesion> sesiones) {
        return sesiones.stream().filter(s -> asistencia.getIdEvento().equals(s.eventoId()))
            .filter(s -> Objects.equals(asistencia.getFechaAsistencia(), s.fecha()))
            .filter(s -> asistencia.getFechaHoraEntrada() == null || entradaValida(s, asistencia.getFechaHoraEntrada()))
            .toList();
    }

    private boolean entradaValida(AgendaClient.Sesion sesion, LocalDateTime entrada) {
        return entrada != null && sesion.fecha().equals(entrada.toLocalDate())
            && !entrada.toLocalTime().isBefore(sesion.horaInicio()) && entrada.toLocalTime().isBefore(sesion.horaFin());
    }

    private InscripcionClienteDto consultarInscripcion(Long id) {
        try { return inscripcionClient.obtenerInscripcion(id); }
        catch (FeignException ex) { throw FeignErrores.traducir(ex,"inscripciones"); }
    }

    private List<AgendaClient.Sesion> consultarSesiones(Long id) {
        try {
            var resultado = agendaClient.sesiones(id);
            if (resultado == null || resultado.stream().anyMatch(s -> s == null || s.id() == null || s.fecha() == null
                || s.horaInicio() == null || s.horaFin() == null || !s.horaFin().isAfter(s.horaInicio())
                || s.estadoDisponibilidad() == null || !Set.of("RESERVADO","CANCELADO","POSPUESTO","BLOQUEADO").contains(s.estadoDisponibilidad())))
                throw error(HttpStatus.BAD_GATEWAY,"Agenda devolvio sesiones incompletas");
            return resultado;
        } catch (FeignException ex) { throw FeignErrores.traducir(ex,"agenda"); }
    }

    private List<AgendaClient.Sesion> consultarVigentes(Long eventoId, LocalDate fecha) {
        try { return agendaClient.vigentes(eventoId, fecha.toString()); }
        catch (FeignException ex) { throw FeignErrores.traducir(ex,"agenda"); }
    }

    @Override
        public AsistenciaDto getAsistenciaById(Long id) { return AsistenciaMapper.mapToAsistenciaDto(buscar(id)); }

    @Override
        public List<AsistenciaDto> getAllAsistencias() {
        return asistenciaRepository.findByEstatus(1).stream().map(AsistenciaMapper::mapToAsistenciaDto).toList();
    }

    @Override
    @Transactional
        public AsistenciaDto updateAsistencia(Long id, AsistenciaDto dto) {
        Asistencia asistencia = buscar(id);
        if (dto.getMotivoCorreccion() == null || dto.getMotivoCorreccion().isBlank() || dto.getMotivoCorreccion().length() > 500)
            throw error(HttpStatus.BAD_REQUEST,"Indique motivoCorreccion de 1 a 500 caracteres");
        if ((dto.getIdEvento() != null && !dto.getIdEvento().equals(asistencia.getIdEvento()))
            || (dto.getIdEstudiante() != null && !dto.getIdEstudiante().equals(asistencia.getIdEstudiante()))
            || (dto.getIdInscripcion() != null && !dto.getIdInscripcion().equals(asistencia.getIdInscripcion()))
            || (dto.getFechaAsistencia() != null && !dto.getFechaAsistencia().equals(asistencia.getFechaAsistencia())))
            throw error(HttpStatus.BAD_REQUEST,"Las referencias y la fecha historica no se cambian con una correccion");
        InscripcionClient.Referencia referencia;
        try { referencia = inscripcionClient.obtenerReferencia(asistencia.getIdInscripcion()); }
        catch (FeignException ex) { throw FeignErrores.traducir(ex,"inscripciones"); }
        if (referencia != null && (!asistencia.getIdInscripcion().equals(referencia.id())
            || !asistencia.getIdEvento().equals(referencia.eventoId())
            || !asistencia.getIdEstudiante().equals(referencia.estudianteId())))
            throw error(HttpStatus.BAD_GATEWAY,"La referencia de inscripcion no corresponde a la asistencia");
        if (referencia == null || referencia.agendaId() == null)
            throw error(HttpStatus.CONFLICT,"La asistencia requiere una referencia de agenda");
        List<AgendaClient.Sesion> sesiones = consultarSesiones(referencia.agendaId());
        Long sesionId = dto.getSesionId() == null ? asistencia.getSesionId() : dto.getSesionId();
        if (sesionId == null) {
            List<AgendaClient.Sesion> candidatas = coincidenciasHistoricas(asistencia, sesiones);
            if (candidatas.size() != 1) throw error(HttpStatus.CONFLICT,"Indique sesionId para resolver el registro historico");
            sesionId = candidatas.getFirst().id();
        }
        if (asistencia.getSesionId() != null && !asistencia.getSesionId().equals(sesionId))
            throw error(HttpStatus.CONFLICT,"La sesion de una asistencia ya vinculada es inmutable");
        Long seleccion = sesionId;
        AgendaClient.Sesion sesion = sesiones.stream().filter(s -> seleccion.equals(s.id())).findFirst()
            .orElseThrow(() -> error(HttpStatus.CONFLICT,"La sesion no pertenece a la agenda del alumno"));
        boolean asistio = dto.getAsistio() == null ? Boolean.TRUE.equals(asistencia.getAsistio()) : dto.getAsistio();
        LocalDateTime entrada = dto.getFechaHoraEntrada() == null ? asistencia.getFechaHoraEntrada() : dto.getFechaHoraEntrada();
        LocalDateTime instanteCorreccion = ahora();
        if (!sesion.fecha().equals(asistencia.getFechaAsistencia())
            || sesion.fecha().atTime(sesion.horaInicio()).isAfter(instanteCorreccion)
            || asistio && (!"RESERVADO".equals(sesion.estadoDisponibilidad())
            || entrada != null && (!entradaValida(sesion, entrada) || entrada.isAfter(instanteCorreccion))))
            throw error(HttpStatus.CONFLICT,"La sesion debe haber iniciado y la entrada, si se informa, debe corresponder a su horario real");
        CorreccionAsistencia auditoria = new CorreccionAsistencia();
        auditoria.setAsistenciaId(id);
        auditoria.setFechaCorreccion(instanteCorreccion);
        auditoria.setRealizadaPor(Identidad.usuarioId());
        auditoria.setMotivo(dto.getMotivoCorreccion().strip());
        auditoria.setAntes(describir(asistencia));
        asistencia.setSesionId(seleccion);
        asistencia.setAsistio(asistio);
        asistencia.setFechaHoraEntrada(asistio ? entrada : null);
        asistencia.setMetodoValidacion(MetodoValidacion.MANUAL);
        if (asistencia.getFechaRegistro() == null) {
            asistencia.setFechaRegistro(instanteCorreccion);
            asistencia.setRegistradoPor(Identidad.usuarioId());
        }
        auditoria.setDespues(describir(asistencia));
        asistenciaRepository.saveAndFlush(asistencia);
        correcciones.save(auditoria);
        return AsistenciaMapper.mapToAsistenciaDto(asistencia);
    }

    private String describir(Asistencia asistencia) {
        return "sesion="+asistencia.getSesionId()+", fecha="+asistencia.getFechaAsistencia()
            +", entrada="+asistencia.getFechaHoraEntrada()+", asistio="+asistencia.getAsistio()
            +", metodo="+asistencia.getMetodoValidacion()+", estatus="+asistencia.getEstatus();
    }

    @Override
    @Transactional
        public void deleteAsistencia(Long id) {
        Asistencia asistencia = buscar(id);
        CorreccionAsistencia auditoria = new CorreccionAsistencia();
        auditoria.setAsistenciaId(id);
        auditoria.setFechaCorreccion(ahora());
        auditoria.setRealizadaPor(Identidad.usuarioId());
        auditoria.setMotivo("Baja administrativa mediante DELETE");
        auditoria.setAntes(describir(asistencia));
        asistencia.setEstatus(0);
        auditoria.setDespues(describir(asistencia));
        asistenciaRepository.saveAndFlush(asistencia);
        correcciones.save(auditoria);
    }

    private Asistencia buscar(Long id) {
        return asistenciaRepository.findById(id).filter(a -> Integer.valueOf(1).equals(a.getEstatus()))
            .orElseThrow(() -> error(HttpStatus.NOT_FOUND,"Asistencia inexistente"));
    }

    @Override
        public List<AsistenciaDto> getAsistenciasByEvento(Long idEvento) {
        return asistenciaRepository.findByIdEventoAndEstatus(idEvento, 1).stream().map(AsistenciaMapper::mapToAsistenciaDto).toList();
    }

    @Override
        public List<AsistenciaDto> getAsistenciasByEventoYEstudiante(Long idEvento, Long idEstudiante) {
        return asistenciaRepository.findByIdEventoAndIdEstudianteAndEstatus(idEvento, idEstudiante, 1).stream()
            .map(AsistenciaMapper::mapToAsistenciaDto).toList();
    }

    @Override
        public ResumenAsistenciaDto getResumen(Long idEvento, Long idEstudiante) {
        var historial = asistenciaRepository.findByIdEventoAndIdEstudianteAndEstatus(idEvento, idEstudiante, 1);
        var inscripciones = referencias(idEvento, idEstudiante, historial);
        // Un resumen sin inscripciones tambien debe incluir la huella del estado
        // actual: no cumplir los requisitos no es un fallo del contrato HTTP.
        Map<Long, List<AgendaClient.Sesion>> porInscripcion = new HashMap<>();
        for (var inscripcion : inscripciones) {
            if (inscripcion.agendaId() == null) continue;
            porInscripcion.put(inscripcion.id(), consultarSesiones(inscripcion.agendaId()).stream()
                .filter(s -> idEvento.equals(s.eventoId()) && inscripcion.agendaId().equals(s.agendaId())).toList());
        }
        var sesiones = porInscripcion.values().stream().flatMap(List::stream).distinct().toList();
        var requeridas = sesiones.stream().filter(s -> !"CANCELADO".equals(s.estadoDisponibilidad())).toList();
        Set<Long> confirmadas = new HashSet<>();
        int ambiguas = (int)inscripciones.stream().filter(i -> i.agendaId() == null).count();
        for (var asistencia : historial) {
            var propias = porInscripcion.get(asistencia.getIdInscripcion());
            if (propias == null) continue;
            Long sesionId = asistencia.getSesionId();
            if (sesionId == null) {
                var candidatas = coincidenciasHistoricas(asistencia, propias);
                if (candidatas.size() != 1) { ambiguas++;
                    continue;
                }
                sesionId = candidatas.getFirst().id();
            }
            Long identificador = sesionId;
            if (propias.stream().noneMatch(s -> identificador.equals(s.id()))) { ambiguas++;
                continue;
            }
            if (Boolean.TRUE.equals(asistencia.getAsistio()) && !confirmadas.add(sesionId)) ambiguas++;
        }
        int total = requeridas.size();
        int asistidas = (int)requeridas.stream().filter(s -> confirmadas.contains(s.id())).count();
        boolean terminadas = requeridas.stream().allMatch(s -> "RESERVADO".equals(s.estadoDisponibilidad())
            && !s.fecha().atTime(s.horaFin()).isAfter(ahora()));
        var resumen = new ResumenAsistenciaDto(idEvento, idEstudiante, total, asistidas,
            total == 0 ? 0.0 : Math.round(asistidas*10000.0/total)/100.0,
            total > 0 && ambiguas == 0 && terminadas && asistidas == total);
        resumen.setTotalSesiones(total);
        resumen.setSesionesAsistidas(asistidas);
        resumen.setRegistrosPorRevisar(ambiguas);
        var partes = new ArrayList<String>();
        inscripciones.forEach(i -> partes.add("I:"+i.id()+":"+i.agendaId()));
        sesiones.forEach(s -> partes.add("S:"+s.id()+":"+s.fecha()+":"+s.horaInicio()+":"+s.horaFin()+":"+s.estadoDisponibilidad()));
        historial.forEach(a -> partes.add("A:"+a.getId()+":"+a.getSesionId()+":"+a.getVersion()+":"
            +a.getAsistio()+":"+a.getFechaAsistencia()+":"+a.getFechaHoraEntrada()));
        Collections.sort(partes);
        try {
            resumen.setHuella(HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(String.join("|", partes).getBytes(java.nio.charset.StandardCharsets.UTF_8))));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
        return resumen;
    }

    private List<InscripcionClient.Referencia> referencias(Long eventoId, Long estudianteId, List<Asistencia> historial) {
        try {
            var referencias = inscripcionClient.listar(eventoId, estudianteId);
            if (referencias == null) throw error(HttpStatus.BAD_GATEWAY,"Inscripciones no devolvio la lista solicitada");
            if (referencias.isEmpty()) {
                referencias = new ArrayList<>();
                for (Long id : historial.stream().map(Asistencia::getIdInscripcion).filter(Objects::nonNull).distinct().toList())
                    referencias.add(inscripcionClient.obtenerReferencia(id));
            }
            for (var referencia : referencias) {
                if (referencia == null || referencia.id() == null)
                    throw error(HttpStatus.BAD_GATEWAY,"Referencia de inscripcion incompleta");
                if (!eventoId.equals(referencia.eventoId()) || !estudianteId.equals(referencia.estudianteId()))
                    throw error(HttpStatus.BAD_GATEWAY,"La referencia de inscripcion no corresponde al alumno");
            }
            return referencias;
        } catch (FeignException ex) { throw FeignErrores.traducir(ex,"inscripciones"); }
    }

    @Override
        public ConteoAsistenciaDto getConteo(Long idEvento) {
        return new ConteoAsistenciaDto(idEvento, asistenciaRepository.countByIdEventoAndAsistioAndEstatus(idEvento, true, 1));
    }

    private LocalDateTime ahora() { return LocalDateTime.now(ZoneId.of("America/Mexico_City")); }
    private ResponseStatusException error(HttpStatus status, String mensaje) { return new ResponseStatusException(status, mensaje); }


    public boolean puedeGestionarEvento(Long eventoId) {
        if (Identidad.administrador()) { return true; }
        if (!Identidad.organizador() || eventoId == null) { return false; }
        try {
            EventoClient.AccesoEvento evento = eventosAcceso.accesoEvento(eventoId);
            return evento != null && Identidad.usuarioId().equals(evento.organizadorId());
        } catch (feign.FeignException ex) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                "No fue posible comprobar el evento a cargo");
        }
    }

    public boolean puedeAccederAsistencia(Long id, boolean lectura) {
        if (Identidad.administrador()) { return true; }
        if (id == null) { return false; }
        return asistenciaRepository.findById(id).map(fila ->
            lectura && (Identidad.docente() || Identidad.usuarioId().equals(fila.getIdEstudiante()))
            || puedeGestionarEvento(fila.getIdEvento())).orElse(false);
    }

    public boolean puedeConsultarAsistenciaEvento(Long eventoId, Long estudianteId) {
        return Identidad.administrador() || Identidad.docente() || puedeGestionarEvento(eventoId)
            || Identidad.usuarioId().equals(estudianteId);
    }

    public void validarSolicitudAsistencia(AsistenciaDto dto, boolean alta) {
        if (Identidad.interno() || Identidad.administrador()) { return; }
        if ((alta && dto.getIdEvento() == null)
            || (dto.getIdEvento() != null && !puedeGestionarEvento(dto.getIdEvento()))) {
            throw new org.springframework.security.access.AccessDeniedException("Evento fuera del alcance del solicitante");
        }
    }

    public List<AsistenciaDto> filtrarAsistencias(List<AsistenciaDto> filas) {
        if (Identidad.interno() || Identidad.administrador() || Identidad.docente()) { return filas; }
        Map<Long, Boolean> eventos = new HashMap<>();
        return filas.stream().filter(fila -> Identidad.usuarioId().equals(fila.getIdEstudiante())
            || fila.getIdEvento() != null && eventos.computeIfAbsent(fila.getIdEvento(), this::puedeGestionarEvento)).toList();
    }

}
