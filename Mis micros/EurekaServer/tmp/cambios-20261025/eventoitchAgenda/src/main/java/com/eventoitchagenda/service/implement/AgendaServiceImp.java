package com.eventoitchagenda.service.implement;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import com.eventoitchagenda.client.*;
import com.eventoitchagenda.dto.*;
import com.eventoitchagenda.entity.*;
import com.eventoitchagenda.exception.ApiException;
import com.eventoitchagenda.mapper.AgendaMapper;
import com.eventoitchagenda.repository.*;
import com.eventoitchagenda.service.AgendaService;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AgendaServiceImp implements AgendaService {
    private static final List<EstadoDisponibilidad> OCUPAN =
        List.of(EstadoDisponibilidad.RESERVADO, EstadoDisponibilidad.BLOQUEADO);

    private final AgendaRepository repository;
    private final SesionAgendaRepository sesiones;
    private final SolicitudQrRepository solicitudes;
    @org.springframework.beans.factory.annotation.Value("${app.agenda.max-dias:366}") private int maxDias;
    private final EventoClient eventos;
    private final EspacioClient espacios;
    private final ConsultaRemota remoto;
    private final Validator validator;

    public List<AgendaDto> listar(Long eventoId, Long espacioId, LocalDate fecha) {
        if (eventoId != null) validarId(eventoId, "eventoId");
        if (espacioId != null) validarId(espacioId, "espacioId");
        return repository.buscarVisibles(eventoId, espacioId, fecha).stream()
            .map(this::resumen).toList();
    }

    /** Los filtros se aplican a la misma sesion efectiva, no solo al rango base. */
    public List<AgendaDto> buscar(AgendaFiltroDto f) {
        if (f.getEventoId()!=null) validarId(f.getEventoId(),"eventoId");
        if (f.getEspacioId()!=null) validarId(f.getEspacioId(),"espacioId");
        if (f.getFecha()!=null && (f.getFechaInicio()!=null || f.getFechaFin()!=null))
            throw new ApiException(HttpStatus.BAD_REQUEST,"Use fecha o fechaInicio/fechaFin, sin mezclarlas");
        LocalDate desde=f.getFecha()!=null?f.getFecha():f.getFechaInicio();
        LocalDate hasta=f.getFecha()!=null?f.getFecha():f.getFechaFin();
        if(desde!=null&&hasta!=null&&hasta.isBefore(desde))
            throw new ApiException(HttpStatus.BAD_REQUEST,"fechaFin debe ser igual o posterior a fechaInicio");
        if((f.getHoraInicio()==null)!=(f.getHoraFin()==null))
            throw new ApiException(HttpStatus.BAD_REQUEST,"El rango de horas requiere horaInicio y horaFin");
        if(f.getHora()!=null&&(f.getHoraInicio()!=null||f.getHoraFin()!=null))
            throw new ApiException(HttpStatus.BAD_REQUEST,"Use hora o horaInicio/horaFin, sin mezclarlas");
        if(f.getHoraInicio()!=null) validarHorario(LocalDate.of(2000,1,1),f.getHoraInicio(),f.getHoraFin());
        if(f.getHora()!=null&&f.getHora().getNano()!=0)
            throw new ApiException(HttpStatus.BAD_REQUEST,"Las horas no admiten fracciones de segundo");
        java.util.Set<Long> eventosEncontrados=null,espaciosEncontrados=null;
        if(f.getNombreEvento()!=null) {
            String nombre=nombre(f.getNombreEvento());
            var catalogo=remoto.consultar("Eventos",eventos::listar);
            eventosEncontrados=new java.util.HashSet<>();
            for(var e:catalogo) {
                if(e==null||e.id()==null||e.nombre()==null)throw remoto.contrato("Eventos");
                if(e.nombre().toLowerCase(java.util.Locale.ROOT).contains(nombre))eventosEncontrados.add(e.id());
            }
        }
        if(f.getNombreEspacio()!=null) {
            String nombre=nombre(f.getNombreEspacio());
            var catalogo=remoto.consultar("Espacios",espacios::listar);
            espaciosEncontrados=new java.util.HashSet<>();
            for(var e:catalogo) {
                if(e==null||e.id()==null||e.nombre()==null)throw remoto.contrato("Espacios");
                if(e.nombre().toLowerCase(java.util.Locale.ROOT).contains(nombre))espaciosEncontrados.add(e.id());
            }
        }
        final var idsEventos=eventosEncontrados; final var idsEspacios=espaciosEncontrados;
        boolean conSesion=desde!=null||hasta!=null||f.getHora()!=null||f.getHoraInicio()!=null;
        return repository.filtrar(f.getEventoId(),f.getEspacioId(),conSesion,desde,hasta,
            f.getHora(),f.getHoraInicio(),f.getHoraFin()).stream()
            .filter(a->idsEventos==null||idsEventos.contains(a.getEventoId()))
            .filter(a->idsEspacios==null||idsEspacios.contains(a.getEspacioId()))
            .map(this::resumen).toList();
    }
    private String nombre(String valor) {
        if(valor.isBlank()||valor.length()>120)
            throw new ApiException(HttpStatus.BAD_REQUEST,"Nombre debe tener entre 1 y 120 caracteres");
        return valor.strip().toLowerCase(java.util.Locale.ROOT);
    }

    public AgendaDto obtener(Long id) {
        return resumen(buscar(id));
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public AgendaDto crear(AgendaDto dto) {
        validarDatos(dto);
        EstadoDisponibilidad estado = dto.getEstadoDisponibilidad() == null
            ? EstadoDisponibilidad.RESERVADO : dto.getEstadoDisponibilidad();
        validarReferencias(dto);
        Agenda entity = AgendaMapper.toEntity(dto);
        entity.setEstadoDisponibilidad(estado);
        entity=repository.saveAndFlush(entity);
        sincronizarSesiones(entity);
        solicitudes.save(new com.eventoitchagenda.entity.SolicitudQr(entity.getEventoId()));
        return resumen(entity);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public AgendaDto actualizar(Long id, AgendaDto dto) {
        validarDatos(dto);
        Agenda entity = buscar(id);
        EstadoDisponibilidad estado = dto.getEstadoDisponibilidad() == null
            ? entity.getEstadoDisponibilidad() : dto.getEstadoDisponibilidad();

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

        Long eventoAnterior=entity.getEventoId();
        entity.setEventoId(dto.getEventoId());
        entity.setEspacioId(dto.getEspacioId());
        entity.setFechaInicio(dto.getFechaInicio());
        entity.setFechaFin(dto.getFechaFin());
        entity.setHoraInicio(dto.getHoraInicio());
        entity.setHoraFin(dto.getHoraFin());
        entity.setEstadoDisponibilidad(estado);
        entity=repository.saveAndFlush(entity);
        sincronizarSesiones(entity);
        solicitudes.save(new SolicitudQr(entity.getEventoId()));
        if(!eventoAnterior.equals(entity.getEventoId()))solicitudes.save(new SolicitudQr(eventoAnterior));
        return resumen(entity);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void eliminar(Long id) {
        Agenda entity = buscar(id);
        entity.setEliminado(true);
        entity.setFechaEliminacion(LocalDateTime.now());
        repository.saveAndFlush(entity);
        sincronizarSesiones(entity);
        solicitudes.save(new SolicitudQr(entity.getEventoId()));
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
        if(java.time.temporal.ChronoUnit.DAYS.between(dto.getFechaInicio(),dto.getFechaFin())>=maxDias)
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
        EventoClient.Evento evento = remoto.consultar("Eventos", () -> eventos.obtener(dto.getEventoId()));
        if (!Objects.equals(evento.id(), dto.getEventoId()) || evento.activo() == null
            || evento.espacioId() == null || evento.espacioId() <= 0) throw remoto.contrato("Eventos");
        if (!evento.activo())
            throw new ApiException(HttpStatus.CONFLICT, "El evento no esta activo");
        if (!evento.espacioId().equals(dto.getEspacioId()))
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                "El espacio no corresponde al evento consultado");
        EspacioClient.Espacio espacio = consultarEspacio(dto.getEspacioId());
        if (!estaDisponible(espacio))
            throw new ApiException(HttpStatus.CONFLICT, "El espacio esta inactivo o no disponible");
    }

    private EspacioClient.Espacio consultarEspacio(Long id) {
        EspacioClient.Espacio espacio = remoto.consultar("Espacios", () -> espacios.obtener(id));
        if (!Objects.equals(espacio.id(), id) || espacio.estado() == null || espacio.estatus() == null
            || (espacio.estatus() != 0 && espacio.estatus() != 1)
            || (!"DISPONIBLE".equalsIgnoreCase(espacio.estado())
                && !"MANTENIMIENTO".equalsIgnoreCase(espacio.estado()))) throw remoto.contrato("Espacios");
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

    public List<SesionAgendaDto> sesiones(Long agendaId){
        buscar(agendaId);
        return sesiones.findByAgendaIdOrderByFechaOriginal(agendaId).stream().filter(s->!s.isEliminado()).map(AgendaMapper::sesion).toList();
    }
    public List<SesionAgendaDto> sesionesEvento(Long eventoId, LocalDate fecha){
        validarId(eventoId,"eventoId");
        return sesiones.reservadas(eventoId).stream().filter(s->fecha==null||fecha.equals(s.getFecha())).map(AgendaMapper::sesion).toList();
    }
    @Transactional(isolation=Isolation.SERIALIZABLE)
    public SesionAgendaDto reprogramar(Long agendaId,LocalDate original,SesionAgendaRequestDto dto){
        Agenda agenda=buscar(agendaId);
        if(agenda.getEstadoDisponibilidad()==EstadoDisponibilidad.CANCELADO)throw new ApiException(HttpStatus.CONFLICT,"Reactive la agenda antes de modificar sesiones");
        if(dto==null||!validator.validate(dto).isEmpty())throw new ApiException(HttpStatus.BAD_REQUEST,"Fecha y horario de sesion invalidos");
        SesionAgenda sesion=buscarSesion(agendaId,original);
        sesion.setFecha(dto.fecha());sesion.setHoraInicio(dto.horaInicio());sesion.setHoraFin(dto.horaFin());
        sesion.setEstadoDisponibilidad(dto.estadoDisponibilidad()==null?EstadoDisponibilidad.RESERVADO:dto.estadoDisponibilidad());
        sesion.setModificada(true);
        sesiones.saveAndFlush(sesion);
        comprobarOcupacion(sesion);
        solicitudes.save(new SolicitudQr(agenda.getEventoId()));
        return AgendaMapper.sesion(sesion);
    }
    @Transactional(isolation=Isolation.SERIALIZABLE)
    public void cancelarSesion(Long agendaId,LocalDate original){
        Agenda agenda=buscar(agendaId);var sesion=buscarSesion(agendaId,original);
        sesion.setEstadoDisponibilidad(EstadoDisponibilidad.CANCELADO);sesion.setModificada(true);
        sesiones.saveAndFlush(sesion);solicitudes.save(new SolicitudQr(agenda.getEventoId()));
    }
    private SesionAgenda buscarSesion(Long agendaId,LocalDate original){
        return sesiones.findByAgendaIdOrderByFechaOriginal(agendaId).stream()
            .filter(s->!s.isEliminado()&&s.getFechaOriginal().equals(original)).findFirst()
            .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Sesion original inexistente"));
    }
    private AgendaDto resumen(Agenda entity){
        AgendaDto dto=AgendaMapper.toDto(entity);
        dto.setSesiones(sesiones.findByAgendaIdOrderByFechaOriginal(entity.getId()).stream()
            .filter(s->!s.isEliminado()).map(AgendaMapper::sesion).toList());
        if(entity.getEstadoDisponibilidad()==EstadoDisponibilidad.RESERVADO&&!Boolean.TRUE.equals(entity.getEliminado())){
            var fechas=dto.getSesiones().stream().filter(s->s.estadoDisponibilidad()==EstadoDisponibilidad.RESERVADO).map(SesionAgendaDto::fecha).sorted().toList();
            if(!fechas.isEmpty()){dto.setFechaInicioEfectiva(fechas.getFirst());dto.setFechaFinEfectiva(fechas.getLast());}
        }
        return dto;
    }
    private void comprobarOcupacion(SesionAgenda s){
        if(!s.isEliminado()&&OCUPAN.contains(s.getEstadoDisponibilidad())&&sesiones.contarTraslapes(s.getEspacioId(),s.getFecha(),s.getHoraInicio(),s.getHoraFin(),s.getId(),OCUPAN)>0)
            throw new ApiException(HttpStatus.CONFLICT,"El espacio esta reservado o bloqueado en "+s.getFecha());
    }
    private void sincronizarSesiones(Agenda agenda){
        var todas=sesiones.findByAgendaIdOrderByFechaOriginal(agenda.getId());
        var mapa=new java.util.HashMap<LocalDate,SesionAgenda>();
        todas.forEach(s->mapa.put(s.getFechaOriginal(),s));
        for(var s:todas)s.setEliminado(true);
        for(LocalDate dia=agenda.getFechaInicio();!dia.isAfter(agenda.getFechaFin());dia=dia.plusDays(1)){
            var s=mapa.get(dia);
            if(s==null){s=new SesionAgenda();s.setAgendaId(agenda.getId());s.setFechaOriginal(dia);todas.add(s);}
            s.setEventoId(agenda.getEventoId());s.setEspacioId(agenda.getEspacioId());
            s.setEliminado(Boolean.TRUE.equals(agenda.getEliminado()));
            if(!s.isModificada()){
                s.setFecha(dia);s.setHoraInicio(agenda.getHoraInicio());s.setHoraFin(agenda.getHoraFin());s.setEstadoDisponibilidad(agenda.getEstadoDisponibilidad());
            }
        }
        sesiones.saveAllAndFlush(todas);
        if(OCUPAN.contains(agenda.getEstadoDisponibilidad()))todas.forEach(this::comprobarOcupacion);
    }
    /** Convierte las filas antiguas de fecha unica sin consultar servicios externos. */
    @Transactional(isolation=Isolation.SERIALIZABLE)
    public void migrarSesiones(){
        for(var agenda:repository.findAll()){
            if(sesiones.findByAgendaIdOrderByFechaOriginal(agenda.getId()).isEmpty()){
                sincronizarSesiones(agenda);solicitudes.save(new SolicitudQr(agenda.getEventoId()));
            }
        }
    }
}

