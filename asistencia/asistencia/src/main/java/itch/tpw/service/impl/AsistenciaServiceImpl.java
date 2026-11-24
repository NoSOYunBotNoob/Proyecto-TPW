package itch.tpw.service.impl;

import feign.FeignException;
import itch.tpw.client.*;
import itch.tpw.dto.*;
import itch.tpw.entity.*;
import itch.tpw.mapper.AsistenciaMapper;
import itch.tpw.repository.*;
import itch.tpw.service.AsistenciaService;
import itch.tpw.util.FeignErrores;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AsistenciaServiceImpl implements AsistenciaService {
    private final AsistenciaRepository asistenciaRepository;
    private final InscripcionClient inscripcionClient;
    private final AgendaClient agendaClient;
    private final CorreccionAsistenciaRepository correcciones;

    @Override
    @Transactional
    public AsistenciaDto createAsistencia(AsistenciaDto dto) {
        if (dto.getIdInscripcion()==null || dto.getIdEvento()==null || dto.getIdEstudiante()==null)
            throw error(HttpStatus.BAD_REQUEST,"Inscripcion, evento y estudiante son obligatorios");
        var inscripcion=consultarInscripcion(dto.getIdInscripcion());
        if (!"INSCRITO".equals(inscripcion.getEstado()) || inscripcion.getAgendaId()==null)
            throw error(HttpStatus.CONFLICT,"La inscripcion debe estar confirmada en una agenda");
        if (!dto.getIdEvento().equals(inscripcion.getIdEvento()) || !dto.getIdEstudiante().equals(inscripcion.getIdEstudiante()))
            throw error(HttpStatus.BAD_REQUEST,"La inscripcion no corresponde al alumno y evento");

        boolean porQr=dto.getMetodoValidacion()==MetodoValidacion.QR;
        boolean asistio=porQr || !Boolean.FALSE.equals(dto.getAsistio());
        LocalDateTime entrada=asistio ? (dto.getFechaHoraEntrada()==null ? ahora() : dto.getFechaHoraEntrada()) : null;
        LocalDate fecha=dto.getFechaAsistencia()==null ? (entrada==null ? ahora().toLocalDate() : entrada.toLocalDate()) : dto.getFechaAsistencia();
        var sesiones=consultarSesiones(inscripcion.getAgendaId());
        List<AgendaClient.Sesion> candidatas=sesiones.stream()
            .filter(s -> inscripcion.getAgendaId().equals(s.agendaId()) && dto.getIdEvento().equals(s.eventoId()))
            .filter(s -> "RESERVADO".equals(s.estadoDisponibilidad()) && fecha.equals(s.fecha()))
            .filter(s -> dto.getSesionId()==null || dto.getSesionId().equals(s.id()))
            .filter(s -> !asistio || entradaValida(s,entrada))
            .toList();
        if (candidatas.size()!=1)
            throw error(HttpStatus.CONFLICT,"Indique una sesion reservada unica para la fecha y hora de entrada");
        var sesion=candidatas.getFirst();
        if (sesion.id()==null) throw error(HttpStatus.BAD_GATEWAY,"Agenda no devolvio el identificador de sesion");
        if (porQr) {
            var vigentes=consultarVigentes(dto.getIdEvento(),fecha);
            if (!fecha.equals(ahora().toLocalDate()) || !entradaValida(sesion,ahora())
                    || vigentes.stream().noneMatch(s -> sesion.id().equals(s.id())))
                throw error(HttpStatus.CONFLICT,"La sesion del QR ya no esta vigente");
        } else if (fecha.isAfter(ahora().toLocalDate()) || (entrada!=null && entrada.isAfter(ahora()))) {
            throw error(HttpStatus.CONFLICT,"No se registra asistencia futura");
        }

        var asistencia=asistenciaRepository.findBySesionIdAndIdEstudiante(sesion.id(),dto.getIdEstudiante()).orElse(null);
        if (asistencia==null) {
            var historicas=asistenciaRepository.findByIdEventoAndIdEstudianteAndSesionIdIsNull(dto.getIdEvento(),dto.getIdEstudiante());
            var posibles=historicas.stream().filter(a -> {
                var coincidencias=coincidenciasHistoricas(a,sesiones);
                return coincidencias.size()==1 && sesion.id().equals(coincidencias.getFirst().id());
            }).toList();
            if (posibles.size()>1) throw error(HttpStatus.CONFLICT,"Hay asistencias historicas duplicadas que requieren revision");
            if (!posibles.isEmpty()) asistencia=posibles.getFirst();
        }
        if (asistencia!=null && Integer.valueOf(1).equals(asistencia.getEstatus())
                && Boolean.TRUE.equals(asistencia.getAsistio())
                && dto.getIdInscripcion().equals(asistencia.getIdInscripcion())) {
            asistencia.setSesionId(sesion.id());
            asistenciaRepository.saveAndFlush(asistencia);
            var existente=AsistenciaMapper.mapToAsistenciaDto(asistencia);
            existente.setRegistradaAhora(false);
            return existente;
        }
        if (asistencia!=null && (!dto.getIdInscripcion().equals(asistencia.getIdInscripcion())
                || (Integer.valueOf(1).equals(asistencia.getEstatus()) && (!porQr || Boolean.TRUE.equals(asistencia.getAsistio())))))
            throw error(HttpStatus.CONFLICT,"La sesion ya tiene asistencia registrada");
        if (asistencia==null) {
            asistencia=AsistenciaMapper.mapToAsistencia(dto);
            asistencia.setId(null);
        }
        asistencia.setSesionId(sesion.id());
        asistencia.setFechaAsistencia(fecha);
        asistencia.setFechaHoraEntrada(entrada);
        asistencia.setMetodoValidacion(dto.getMetodoValidacion()==null ? MetodoValidacion.MANUAL : dto.getMetodoValidacion());
        asistencia.setAsistio(asistio);
        asistencia.setEstatus(1);
        try {
            var respuesta=AsistenciaMapper.mapToAsistenciaDto(asistenciaRepository.saveAndFlush(asistencia));
            respuesta.setRegistradaAhora(true);
            return respuesta;
        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof org.hibernate.exception.ConstraintViolationException c
                    && c.getConstraintName()!=null && c.getConstraintName().contains("uk_asistencia_sesion_estudiante"))
                throw error(HttpStatus.CONFLICT,"La sesion ya tiene asistencia registrada");
            throw ex;
        }
    }

    private List<AgendaClient.Sesion> coincidenciasHistoricas(Asistencia asistencia,List<AgendaClient.Sesion> sesiones) {
        return sesiones.stream().filter(s -> asistencia.getIdEvento().equals(s.eventoId()))
            .filter(s -> Objects.equals(asistencia.getFechaAsistencia(),s.fecha()))
            .filter(s -> asistencia.getFechaHoraEntrada()==null || entradaValida(s,asistencia.getFechaHoraEntrada()))
            .toList();
    }

    private boolean entradaValida(AgendaClient.Sesion sesion,LocalDateTime entrada) {
        return entrada!=null && sesion.fecha().equals(entrada.toLocalDate())
            && !entrada.toLocalTime().isBefore(sesion.horaInicio()) && entrada.toLocalTime().isBefore(sesion.horaFin());
    }

    private InscripcionClienteDto consultarInscripcion(Long id) {
        try { return inscripcionClient.obtenerInscripcion(id); }
        catch (FeignException ex) { throw FeignErrores.traducir(ex,"inscripciones"); }
    }

    private List<AgendaClient.Sesion> consultarSesiones(Long id) {
        try {
            var resultado=agendaClient.sesiones(id);
            if (resultado==null || resultado.stream().anyMatch(s -> s==null || s.id()==null || s.fecha()==null
                    || s.horaInicio()==null || s.horaFin()==null || !s.horaFin().isAfter(s.horaInicio())
                    || s.estadoDisponibilidad()==null || !Set.of("RESERVADO","CANCELADO","POSPUESTO","BLOQUEADO").contains(s.estadoDisponibilidad())))
                throw error(HttpStatus.BAD_GATEWAY,"Agenda devolvio sesiones incompletas");
            return resultado;
        } catch (FeignException ex) { throw FeignErrores.traducir(ex,"agenda"); }
    }

    private List<AgendaClient.Sesion> consultarVigentes(Long eventoId,LocalDate fecha) {
        try { return agendaClient.vigentes(eventoId,fecha.toString()); }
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
    public AsistenciaDto updateAsistencia(Long id,AsistenciaDto dto) {
        var asistencia=buscar(id);
        if (dto.getMotivoCorreccion()==null || dto.getMotivoCorreccion().isBlank() || dto.getMotivoCorreccion().length()>500)
            throw error(HttpStatus.BAD_REQUEST,"Indique motivoCorreccion de 1 a 500 caracteres");
        if ((dto.getIdEvento()!=null && !dto.getIdEvento().equals(asistencia.getIdEvento()))
                || (dto.getIdEstudiante()!=null && !dto.getIdEstudiante().equals(asistencia.getIdEstudiante()))
                || (dto.getIdInscripcion()!=null && !dto.getIdInscripcion().equals(asistencia.getIdInscripcion()))
                || (dto.getFechaAsistencia()!=null && !dto.getFechaAsistencia().equals(asistencia.getFechaAsistencia())))
            throw error(HttpStatus.BAD_REQUEST,"Las referencias y la fecha historica no se cambian con una correccion");
        InscripcionClient.Referencia referencia;
        try { referencia=inscripcionClient.obtenerReferencia(asistencia.getIdInscripcion()); }
        catch (FeignException ex) { throw FeignErrores.traducir(ex,"inscripciones"); }
        if (referencia!=null && (!asistencia.getIdInscripcion().equals(referencia.id())
                || !asistencia.getIdEvento().equals(referencia.eventoId())
                || !asistencia.getIdEstudiante().equals(referencia.estudianteId())))
            throw error(HttpStatus.BAD_GATEWAY,"La referencia de inscripcion no corresponde a la asistencia");
        if (referencia==null || referencia.agendaId()==null)
            throw error(HttpStatus.CONFLICT,"La asistencia requiere una referencia de agenda");
        var sesiones=consultarSesiones(referencia.agendaId());
        Long sesionId=dto.getSesionId()==null ? asistencia.getSesionId() : dto.getSesionId();
        if (sesionId==null) {
            var candidatas=coincidenciasHistoricas(asistencia,sesiones);
            if (candidatas.size()!=1) throw error(HttpStatus.CONFLICT,"Indique sesionId para resolver el registro historico");
            sesionId=candidatas.getFirst().id();
        }
        if (asistencia.getSesionId()!=null && !asistencia.getSesionId().equals(sesionId))
            throw error(HttpStatus.CONFLICT,"La sesion de una asistencia ya vinculada es inmutable");
        Long seleccion=sesionId;
        var sesion=sesiones.stream().filter(s -> seleccion.equals(s.id())).findFirst()
            .orElseThrow(() -> error(HttpStatus.CONFLICT,"La sesion no pertenece a la agenda del alumno"));
        boolean asistio=dto.getAsistio()==null ? Boolean.TRUE.equals(asistencia.getAsistio()) : dto.getAsistio();
        var entrada=dto.getFechaHoraEntrada()==null ? asistencia.getFechaHoraEntrada() : dto.getFechaHoraEntrada();
        if (!sesion.fecha().equals(asistencia.getFechaAsistencia()) || (asistio && (!entradaValida(sesion,entrada) || entrada.isAfter(ahora()))))
            throw error(HttpStatus.CONFLICT,"La entrada debe corresponder a la fecha y horario reales de la sesion");
        var auditoria=new CorreccionAsistencia();
        auditoria.setAsistenciaId(id);
        auditoria.setFechaCorreccion(ahora());
        auditoria.setMotivo(dto.getMotivoCorreccion().strip());
        auditoria.setAntes(describir(asistencia));
        asistencia.setSesionId(seleccion);
        asistencia.setAsistio(asistio);
        asistencia.setFechaHoraEntrada(asistio ? entrada : null);
        asistencia.setMetodoValidacion(MetodoValidacion.MANUAL);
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
        var asistencia=buscar(id);
        var auditoria=new CorreccionAsistencia();
        auditoria.setAsistenciaId(id);
        auditoria.setFechaCorreccion(ahora());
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
        return asistenciaRepository.findByIdEventoAndEstatus(idEvento,1).stream().map(AsistenciaMapper::mapToAsistenciaDto).toList();
    }

    @Override
    public List<AsistenciaDto> getAsistenciasByEventoYEstudiante(Long idEvento,Long idEstudiante) {
        return asistenciaRepository.findByIdEventoAndIdEstudianteAndEstatus(idEvento,idEstudiante,1).stream()
            .map(AsistenciaMapper::mapToAsistenciaDto).toList();
    }

    @Override
    public ResumenAsistenciaDto getResumen(Long idEvento,Long idEstudiante) {
        var historial=asistenciaRepository.findByIdEventoAndIdEstudianteAndEstatus(idEvento,idEstudiante,1);
        var inscripciones=referencias(idEvento,idEstudiante,historial);
        if (inscripciones.isEmpty() || inscripciones.stream().allMatch(i -> i.agendaId()==null))
            return new ResumenAsistenciaDto(idEvento,idEstudiante,0,0,0.0,false);
        Map<Long,List<AgendaClient.Sesion>> porInscripcion=new HashMap<>();
        for (var inscripcion : inscripciones) {
            if (inscripcion.agendaId()==null) continue;
            porInscripcion.put(inscripcion.id(),consultarSesiones(inscripcion.agendaId()).stream()
                .filter(s -> idEvento.equals(s.eventoId()) && inscripcion.agendaId().equals(s.agendaId())).toList());
        }
        var sesiones=porInscripcion.values().stream().flatMap(List::stream).distinct().toList();
        var requeridas=sesiones.stream().filter(s -> !"CANCELADO".equals(s.estadoDisponibilidad())).toList();
        Set<Long> confirmadas=new HashSet<>();
        int ambiguas=(int)inscripciones.stream().filter(i -> i.agendaId()==null).count();
        for (var asistencia : historial) {
            var propias=porInscripcion.get(asistencia.getIdInscripcion());
            if (propias==null) continue;
            Long sesionId=asistencia.getSesionId();
            if (sesionId==null) {
                var candidatas=coincidenciasHistoricas(asistencia,propias);
                if (candidatas.size()!=1) { ambiguas++; continue; }
                sesionId=candidatas.getFirst().id();
            }
            Long identificador=sesionId;
            if (propias.stream().noneMatch(s -> identificador.equals(s.id()))) { ambiguas++; continue; }
            if (Boolean.TRUE.equals(asistencia.getAsistio()) && !confirmadas.add(sesionId)) ambiguas++;
        }
        int total=requeridas.size();
        int asistidas=(int)requeridas.stream().filter(s -> confirmadas.contains(s.id())).count();
        boolean terminadas=requeridas.stream().allMatch(s -> "RESERVADO".equals(s.estadoDisponibilidad())
            && !s.fecha().atTime(s.horaFin()).isAfter(ahora()));
        var resumen=new ResumenAsistenciaDto(idEvento,idEstudiante,total,asistidas,
            total==0 ? 0.0 : Math.round(asistidas*10000.0/total)/100.0,
            total>0 && ambiguas==0 && terminadas && asistidas==total);
        resumen.setTotalSesiones(total);
        resumen.setSesionesAsistidas(asistidas);
        resumen.setRegistrosPorRevisar(ambiguas);
        var partes=new ArrayList<String>();
        inscripciones.forEach(i -> partes.add("I:"+i.id()+":"+i.agendaId()));
        sesiones.forEach(s -> partes.add("S:"+s.id()+":"+s.fecha()+":"+s.horaInicio()+":"+s.horaFin()+":"+s.estadoDisponibilidad()));
        historial.forEach(a -> partes.add("A:"+a.getId()+":"+a.getSesionId()+":"+a.getVersion()+":"
            +a.getAsistio()+":"+a.getFechaAsistencia()+":"+a.getFechaHoraEntrada()));
        Collections.sort(partes);
        try {
            resumen.setHuella(HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(String.join("|",partes).getBytes(java.nio.charset.StandardCharsets.UTF_8))));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
        return resumen;
    }

    private List<InscripcionClient.Referencia> referencias(Long eventoId,Long estudianteId,List<Asistencia> historial) {
        try {
            var referencias=inscripcionClient.listar(eventoId,estudianteId);
            if (referencias==null) throw error(HttpStatus.BAD_GATEWAY,"Inscripciones no devolvio la lista solicitada");
            if (referencias.isEmpty()) {
                referencias=new ArrayList<>();
                for (Long id : historial.stream().map(Asistencia::getIdInscripcion).filter(Objects::nonNull).distinct().toList())
                    referencias.add(inscripcionClient.obtenerReferencia(id));
            }
            for (var referencia : referencias) {
                if (referencia==null || referencia.id()==null)
                    throw error(HttpStatus.BAD_GATEWAY,"Referencia de inscripcion incompleta");
                if (!eventoId.equals(referencia.eventoId()) || !estudianteId.equals(referencia.estudianteId()))
                    throw error(HttpStatus.BAD_GATEWAY,"La referencia de inscripcion no corresponde al alumno");
            }
            return referencias;
        } catch (FeignException ex) { throw FeignErrores.traducir(ex,"inscripciones"); }
    }

    @Override
    public ConteoAsistenciaDto getConteo(Long idEvento) {
        return new ConteoAsistenciaDto(idEvento,asistenciaRepository.countByIdEventoAndAsistioAndEstatus(idEvento,true,1));
    }

    private LocalDateTime ahora() { return LocalDateTime.now(ZoneId.of("America/Mexico_City")); }
    private ResponseStatusException error(HttpStatus status,String mensaje) { return new ResponseStatusException(status,mensaje); }
}
