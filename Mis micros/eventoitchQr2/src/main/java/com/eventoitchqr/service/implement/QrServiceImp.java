package com.eventoitchqr.service.implement;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import com.eventoitchqr.client.*;
import com.eventoitchqr.dto.*;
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
 public QrServiceImp(CodigoQrRepository repository,InscripcionClient inscripciones,AgendaClient agenda,
  UsuarioClient usuarios,EventoClient eventos,AsistenciaClient asistencias,ConsultaRemota remoto,GeneradorQr generador,Validator validator,Clock clock,PlatformTransactionManager manager){
  this.repository=repository;this.inscripciones=inscripciones;this.agenda=agenda;this.usuarios=usuarios;
  this.eventos=eventos;this.asistencias=asistencias;this.remoto=remoto;this.generador=generador;this.validator=validator;this.clock=clock;
  this.tx=new TransactionTemplate(manager);
 }
 public List<CodigoQrDto> listar(){return repository.findAllByEliminadoFalseOrderByIdAsc().stream().map(CodigoQrMapper::toDto).toList();}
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
 public CodigoQrDto obtener(Long id){return CodigoQrMapper.toDto(buscar(id));}

 @Transactional
 public CodigoQrGeneradoDto crear(CodigoQrRequestDto dto){
  validar(dto);
  var seleccion = remoto.consultar("Agenda", () -> agenda.obtener(dto.getAgendaId()));
  if(!dto.getAgendaId().equals(seleccion.id()) || seleccion.eventoId()==null)throw remoto.contrato("Agenda");
  Long eventoId = seleccion.eventoId();
  if (dto.getEventoId() != null && !dto.getEventoId().equals(eventoId))
   throw new ApiException(HttpStatus.BAD_REQUEST,"El evento no corresponde a la agenda");
  validarDia(eventoId,dto.getAgendaId(),dto.getFechaEvento());
  if(repository.findByAgendaIdAndFechaEvento(dto.getAgendaId(),dto.getFechaEvento()).isPresent())
   throw new ApiException(HttpStatus.CONFLICT,"Ya existe QR para la agenda y dia; utilice PUT para regenerarlo");
  var g=generador.generar();var q=nuevo(eventoId,dto.getAgendaId(),dto.getFechaEvento(),g);
  return new CodigoQrGeneradoDto(CodigoQrMapper.toDto(repository.saveAndFlush(q)),g.token());
 }
 /** Idempotente: Agenda puede reintentar la generacion despues de una caida. */
 public List<CodigoQrDto> generarEvento(Long eventoId){
  validarId(eventoId);
  var dias = sesiones(eventoId).stream()
   .map(s -> new DiaAgenda(s.agendaId(), s.fecha())).distinct().toList();
  if(dias.size()>3660)throw new ApiException(HttpStatus.BAD_REQUEST,"Demasiadas sesiones para un evento");
  var resultado=new ArrayList<CodigoQrDto>();
  for(var dia:dias){
   CodigoQr q;
   try{
    q=tx.execute(status->repository.findByAgendaIdAndFechaEvento(dia.agendaId(),dia.fecha())
     .orElseGet(()->repository.saveAndFlush(nuevo(eventoId,dia.agendaId(),dia.fecha(),generador.generar()))));
   }catch(DataIntegrityViolationException carrera){
    q=repository.findByAgendaIdAndFechaEvento(dia.agendaId(),dia.fecha()).orElseThrow(()->carrera);
   }
   if(!Boolean.TRUE.equals(q.getEliminado()))resultado.add(CodigoQrMapper.toDto(q));
  }
  return resultado;
 }
 @Transactional
 public CodigoQrGeneradoDto actualizar(Long id,CodigoQrRequestDto dto){
  validar(dto);var q=bloquear(id);
  if(!Objects.equals(q.getAgendaId(),dto.getAgendaId())||!q.getFechaEvento().equals(dto.getFechaEvento())
      || (dto.getEventoId()!=null && !q.getEventoId().equals(dto.getEventoId())))
   throw new ApiException(HttpStatus.BAD_REQUEST,"La agenda y fecha del QR son inmutables");
  validarDia(q.getEventoId(),q.getAgendaId(),q.getFechaEvento());
  var g=generador.generar();q.setCodigoHash(g.hash());q.setQrImagenBase64Url(g.imagen());q.setFechaGeneracion(ahora());
  q.setEliminado(false);q.setFechaEliminacion(null);
  return new CodigoQrGeneradoDto(CodigoQrMapper.toDto(repository.saveAndFlush(q)),g.token());
 }
 @Transactional public void eliminar(Long id){
  var q=bloquear(id);visible(q);q.setEliminado(true);q.setFechaEliminacion(ahora());repository.saveAndFlush(q);
 }
 /** El QR es compartido; la unicidad del uso pertenece a la asistencia por alumno/dia. */
 @Transactional
 public UsoQrDto validarYUsar(ValidarQrRequestDto dto){
  validar(dto);
  var q=repository.bloquearPorHash(generador.hash(dto.getToken()))
    .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"QR inexistente, revocado o token anterior"));
  visible(q);
  if(q.getAgendaId()==null)throw new ApiException(HttpStatus.GONE,"QR anterior sin agenda; genere uno para la agenda");
  LocalDateTime ahora=ahora();
  if(!ahora.isBefore(q.getFechaExpiracion()))throw new ApiException(HttpStatus.GONE,"QR de un dia expirado");
  if(!q.getFechaEvento().equals(ahora.toLocalDate()))throw new ApiException(HttpStatus.CONFLICT,"El QR corresponde a otro dia");
  var programadas=validarDia(q.getEventoId(),q.getAgendaId(),q.getFechaEvento());
  if(!enHorario(programadas,ahora.toLocalTime()))throw new ApiException(HttpStatus.CONFLICT,"Fuera del horario de la sesion");
  var u=remoto.consultar("Usuarios",()->usuarios.obtener(dto.getEstudianteId()));
  if(!Objects.equals(u.id(),dto.getEstudianteId())||u.rol()==null||u.activo()==null)throw remoto.contrato("Usuarios");
  if(!u.activo()||!"ESTUDIANTE".equalsIgnoreCase(u.rol()))throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,"Se requiere estudiante activo");
  var i=remoto.consultar("Inscripciones",()->inscripciones.buscar(q.getEventoId(),dto.getEstudianteId(),q.getAgendaId()));
  if(i.id()==null||!Objects.equals(i.eventoId(),q.getEventoId())||!Objects.equals(i.estudianteId(),dto.getEstudianteId())||i.eliminado()==null||i.estado()==null)
   throw remoto.contrato("Inscripciones");
  if(i.eliminado()||!"INSCRITO".equals(i.estado())||!q.getAgendaId().equals(i.agendaId()))throw new ApiException(HttpStatus.CONFLICT,"El alumno no tiene una inscripcion confirmada en esta agenda");
  // Consultar nuevamente el horario tras las llamadas remotas.
  var vigentes=validarDia(q.getEventoId(),q.getAgendaId(),q.getFechaEvento());
  var comprobacion=ahora();
  if(!q.getFechaEvento().equals(comprobacion.toLocalDate())||!enHorario(vigentes,comprobacion.toLocalTime()))
    throw new ApiException(HttpStatus.CONFLICT,"La sesion ya no esta vigente");
  var seleccionadas=vigentes.stream().filter(s -> !comprobacion.toLocalTime().isBefore(s.horaInicio())
      && comprobacion.toLocalTime().isBefore(s.horaFin())).toList();
  if(seleccionadas.size()!=1)throw new ApiException(HttpStatus.CONFLICT,"Debe existir una sola sesion vigente para el escaneo");
  Long sesionId=seleccionadas.getFirst().id();
  if(sesionId==null)throw remoto.contrato("Agenda");
  var r=remoto.consultar("Asistencia",()->asistencias.registrar(new AsistenciaClient.Solicitud(i.id(),q.getEventoId(),dto.getEstudianteId(),q.getFechaEvento(),"QR",comprobacion,sesionId)));
  if(!Objects.equals(r.sesionId(),sesionId)||r.id()==null||!Objects.equals(r.inscripcionId(),i.id())||!Objects.equals(r.eventoId(),q.getEventoId())
    ||!Objects.equals(r.estudianteId(),dto.getEstudianteId())||!Objects.equals(r.fechaEvento(),q.getFechaEvento())
    ||r.fechaHoraEntrada()==null||!Boolean.TRUE.equals(r.asistio())||r.registradaAhora()==null)throw remoto.contrato("Asistencia");
  return new UsoQrDto(r.id(),r.inscripcionId(),r.eventoId(),r.estudianteId(),r.fechaEvento(),r.fechaHoraEntrada(),true,r.registradaAhora(),sesionId);
 }
 private List<AgendaClient.Sesion> sesiones(Long eventoId){
  var ss=remoto.consultar("Agenda",()->agenda.sesiones(eventoId));
  for(var s:ss)if(s==null||s.agendaId()==null||!Objects.equals(s.eventoId(),eventoId)||s.fecha()==null||s.horaInicio()==null||s.horaFin()==null
   ||!s.horaFin().isAfter(s.horaInicio())||!"RESERVADO".equals(s.estadoDisponibilidad()))throw remoto.contrato("Agenda");
  return ss;
 }
 private List<AgendaClient.Sesion> validarDia(Long eventoId,Long agendaId,LocalDate dia){
  var e=remoto.consultar("Eventos",()->eventos.obtener(eventoId));
  if(!Objects.equals(e.id(),eventoId)||e.activo()==null)throw remoto.contrato("Eventos");
  if(!e.activo())throw new ApiException(HttpStatus.CONFLICT,"Evento inactivo");
  var ss=sesiones(eventoId).stream().filter(s->agendaId.equals(s.agendaId())&&s.fecha().equals(dia)).toList();
  if(ss.isEmpty())throw new ApiException(HttpStatus.CONFLICT,"No existe sesion reservada para el evento en esa fecha");return ss;
 }
 private boolean enHorario(List<AgendaClient.Sesion> ss,LocalTime hora){
  return ss.stream().anyMatch(s->!hora.isBefore(s.horaInicio())&&hora.isBefore(s.horaFin()));
 }
 private record DiaAgenda(Long agendaId, LocalDate fecha) {}

 private CodigoQr nuevo(Long eventoId,Long agendaId,LocalDate dia,GeneradorQr.Generado g){
  return CodigoQr.builder().eventoId(eventoId).agendaId(agendaId).fechaEvento(dia).codigoHash(g.hash()).qrImagenBase64Url(g.imagen())
   .fechaGeneracion(ahora()).fechaExpiracion(dia.plusDays(1).atStartOfDay()).build();
 }
 public byte[] obtenerImagen(Long id){
  var imagen=buscar(id).getQrImagenBase64Url();
  if(imagen==null||!imagen.startsWith(GeneradorQr.PREFIJO_IMAGEN))throw new ApiException(HttpStatus.NOT_FOUND,"Imagen no disponible");
  return Base64.getDecoder().decode(imagen.substring(GeneradorQr.PREFIJO_IMAGEN.length()));
 }
 private CodigoQr buscar(Long id){validarId(id);return repository.findByIdAndEliminadoFalse(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"QR inexistente"));}
 private CodigoQr bloquear(Long id){validarId(id);return repository.bloquearPorId(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"QR inexistente"));}
 private void visible(CodigoQr q){if(Boolean.TRUE.equals(q.getEliminado()))throw new ApiException(HttpStatus.NOT_FOUND,"QR revocado");}
 private void validarId(Long id){if(id==null||id<=0)throw new ApiException(HttpStatus.BAD_REQUEST,"ID debe ser positivo");}
 private <T>void validar(T dto){if(dto==null||!validator.validate(dto).isEmpty())throw new ApiException(HttpStatus.BAD_REQUEST,"Datos de QR invalidos");}
 private LocalDateTime ahora(){return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);}
}
