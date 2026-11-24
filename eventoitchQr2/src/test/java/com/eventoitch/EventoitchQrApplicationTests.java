package com.eventoitch;
import java.time.*;
import java.util.*;
import com.eventoitchqr.EventoitchQrApplication;
import com.eventoitchqr.client.*;
import com.eventoitchqr.dto.*;
import com.eventoitchqr.exception.ApiException;
import com.eventoitchqr.repository.CodigoQrRepository;
import com.eventoitchqr.service.QrService;
import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes=EventoitchQrApplication.class,properties={
 "spring.datasource.url=jdbc:h2:mem:qr_diario;MODE=MySQL","spring.datasource.driver-class-name=org.h2.Driver",
 "spring.datasource.username=sa","spring.datasource.password=","spring.jpa.hibernate.ddl-auto=create-drop","eureka.client.enabled=false"})
@org.springframework.security.test.context.support.WithMockUser(roles="ADMIN")
class EventoitchQrApplicationTests {
 @Autowired QrService service; @Autowired CodigoQrRepository repository; @Autowired WebApplicationContext context;
 @MockitoBean InscripcionClient inscripciones;@MockitoBean AgendaClient agenda;@MockitoBean UsuarioClient usuarios;
 @MockitoBean EventoClient eventos;@MockitoBean AsistenciaClient asistencias;@MockitoBean Clock clock;
 final LocalDate dia=LocalDate.of(2026,9,1); final ZoneId zona=ZoneId.of("America/Mexico_City");
 final Map<String,AsistenciaClient.Respuesta> registradas=new HashMap<>();
 MockMvc mvc;
 @BeforeEach void preparar(){
  repository.deleteAll();registradas.clear();reloj(dia,10,30);
  when(clock.getZone()).thenReturn(zona);
  when(agenda.obtener(1L)).thenReturn(new AgendaClient.Agenda(1L,1L));
  when(agenda.sesiones(1L)).thenReturn(List.of(sesion(dia),sesion(dia.plusDays(1))));
  when(eventos.obtener(1L)).thenReturn(new EventoClient.Evento(1L,true));
  when(usuarios.obtener(anyLong())).thenAnswer(i->new UsuarioClient.Usuario(i.getArgument(0),"ESTUDIANTE",true));
  when(inscripciones.buscar(eq(1L),anyLong(),eq(1L))).thenAnswer(i->new InscripcionClient.Inscripcion(10L+(Long)i.getArgument(1),1L,i.getArgument(1),"INSCRITO",false,1L));
  when(asistencias.registrar(any())).thenAnswer(i->{
   AsistenciaClient.Solicitud d=i.getArgument(0);
   String k=d.estudianteId()+":"+d.sesionId();
   var anterior=registradas.get(k);
   if(anterior!=null)return new AsistenciaClient.Respuesta(anterior.id(),anterior.inscripcionId(),anterior.eventoId(),anterior.estudianteId(),anterior.fechaEvento(),anterior.fechaHoraEntrada(),"QR",true,false,d.sesionId());
   var r=new AsistenciaClient.Respuesta((long)registradas.size()+1,d.inscripcionId(),d.eventoId(),d.estudianteId(),d.fechaEvento(),LocalDateTime.now(clock),"QR",true,true,d.sesionId());
   registradas.put(k,r);return r;
  });
  mvc=MockMvcBuilders.webAppContextSetup(context).build();
 }
 void reloj(LocalDate d,int hora,int minuto){when(clock.instant()).thenReturn(d.atTime(hora,minuto).atZone(zona).toInstant());}
 AgendaClient.Sesion sesion(LocalDate d){return new AgendaClient.Sesion((long)d.getDayOfMonth(),1L,1L,3L,d,LocalTime.of(10,0),LocalTime.of(11,0),"RESERVADO");}
 CodigoQrRequestDto datos(LocalDate d){var r=new CodigoQrRequestDto();r.setAgendaId(1L);r.setFechaEvento(d);return r;}
 ValidarQrRequestDto scan(String token,Long estudiante){var r=new ValidarQrRequestDto();r.setToken(token);r.setEstudianteId(estudiante);return r;}

 @Test void imagenContieneTokenCompartido()throws Exception{
  var q=service.crear(datos(dia));var image=ImageIO.read(new ByteArrayInputStream(service.obtenerImagen(q.codigoQr().getId())));
  var leido=new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image))));
  assertEquals(q.token(),leido.getText());assertEquals(64,q.codigoQr().getCodigoHash().length());
 }
 @Test void mismoQrPermiteDosAlumnosYReintentoIdempotente(){
  var q=service.crear(datos(dia));
  assertTrue(service.validarYUsar(scan(q.token(),2L)).registradaAhora());
  assertTrue(service.validarYUsar(scan(q.token(),3L)).registradaAhora());
  assertFalse(service.validarYUsar(scan(q.token(),2L)).registradaAhora());
  assertEquals(2,registradas.size());assertEquals(1,repository.count());
 }
 @Test void tokenDistintoCadaDiaYAsistenciaPorDia(){
  var uno=service.crear(datos(dia));var dos=service.crear(datos(dia.plusDays(1)));
  assertNotEquals(uno.token(),dos.token());
  assertTrue(service.validarYUsar(scan(uno.token(),2L)).asistio());
  assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->service.validarYUsar(scan(dos.token(),2L))).getStatus());
  reloj(dia.plusDays(1),10,30);
  assertEquals(HttpStatus.GONE,assertThrows(ApiException.class,()->service.validarYUsar(scan(uno.token(),2L))).getStatus());
  assertTrue(service.validarYUsar(scan(dos.token(),2L)).registradaAhora());assertEquals(2,registradas.size());
 }
 @Test void respetaHorarioIncluyeInicioExcluyeFin(){
  var q=service.crear(datos(dia));reloj(dia,9,59);
  assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->service.validarYUsar(scan(q.token(),2L))).getStatus());
  reloj(dia,10,0);assertTrue(service.validarYUsar(scan(q.token(),2L)).asistio());
  reloj(dia,11,0);assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->service.validarYUsar(scan(q.token(),3L))).getStatus());
 }
 @Test void diaSuspendidoOReprogramadoInvalidaTokenAnterior(){
  var q=service.crear(datos(dia));
  when(agenda.sesiones(1L)).thenReturn(List.of(sesion(dia.plusDays(2))));
  assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->service.validarYUsar(scan(q.token(),2L))).getStatus());
  var nuevos=service.generarEvento(1L);
  assertEquals(dia.plusDays(2),nuevos.getFirst().getFechaEvento());verifyNoInteractions(asistencias);
 }
 @Test void httpFiltraQrPorAgendaYDiaConResumenPaginado()throws Exception{
  service.generarEvento(1L);
  var fecha=dia.plusDays(1);
  mvc.perform(get("/api/qr").param("eventoId","1").param("agendaId","1")
    .param("fechaEvento",fecha.toString()).param("page","0").param("size","1"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
   .andExpect(jsonPath("$[0].fechaEvento").value(fecha.toString()))
   .andExpect(jsonPath("$[0].qrImagenBase64Url").doesNotExist());
  mvc.perform(get("/api/qr").param("agendaId","2").param("fechaEvento",fecha.toString()))
   .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
  mvc.perform(get("/api/qr/agendas/1")).andExpect(status().isOk())
   .andExpect(jsonPath("$.length()").value(2)).andExpect(jsonPath("$[0].qrImagenBase64Url").exists());
 }
 @Test void generacionEnLoteEsIdempotente(){
  assertEquals(2,service.generarEvento(1L).size());var hashes=service.listar().stream().map(CodigoQrDto::getCodigoHash).toList();
  service.generarEvento(1L);assertEquals(2,repository.count());assertEquals(hashes,service.listar().stream().map(CodigoQrDto::getCodigoHash).toList());
 }
 @Test void regenerarInvalidaTokenPeroNoBorraAsistencia(){
  var q=service.crear(datos(dia));service.validarYUsar(scan(q.token(),2L));
  var otro=service.actualizar(q.codigoQr().getId(),datos(dia));
  assertEquals(HttpStatus.NOT_FOUND,assertThrows(ApiException.class,()->service.validarYUsar(scan(q.token(),2L))).getStatus());
  assertFalse(service.validarYUsar(scan(otro.token(),2L)).registradaAhora());assertEquals(1,registradas.size());
 }
 @Test void generaDosQrParaAgendasDelMismoEventoEnLaMismaFecha(){
  var otra = new AgendaClient.Sesion(99L,2L,1L,3L,dia,
      LocalTime.of(11,0),LocalTime.of(12,0),"RESERVADO");
  when(agenda.sesiones(1L)).thenReturn(List.of(sesion(dia),otra));
  var codigos=service.generarEvento(1L);
  assertEquals(List.of(1L,2L),codigos.stream().map(CodigoQrDto::getAgendaId).toList());
 }
 @Test void alumnoConDosAgendasDelMismoEventoRegistraLaInscripcionDeCadaQr(){
  var primera=service.crear(datos(dia));
  assertTrue(service.validarYUsar(scan(primera.token(),2L)).registradaAhora());
  when(agenda.obtener(2L)).thenReturn(new AgendaClient.Agenda(2L,1L));
  when(agenda.sesiones(1L)).thenReturn(List.of(sesion(dia),new AgendaClient.Sesion(
      99L,2L,1L,3L,dia,LocalTime.of(11,0),LocalTime.NOON,"RESERVADO")));
  when(inscripciones.buscar(1L,2L,2L)).thenReturn(new InscripcionClient.Inscripcion(22L,1L,2L,"INSCRITO",false,2L));
  var solicitud=datos(dia);solicitud.setAgendaId(2L);
  var segunda=service.crear(solicitud);reloj(dia,11,30);
  assertTrue(service.validarYUsar(scan(segunda.token(),2L)).registradaAhora());
  assertEquals(2,registradas.size());
  assertEquals(12L,registradas.get("2:1").inscripcionId());
  assertEquals(22L,registradas.get("2:99").inscripcionId());
 }
 @Test void qrDeOtraAgendaNoRegistraAsistencia(){
  var q=service.crear(datos(dia));
  when(inscripciones.buscar(1L,2L,1L)).thenReturn(new InscripcionClient.Inscripcion(12L,1L,2L,"INSCRITO",false,2L));
  assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->service.validarYUsar(scan(q.token(),2L))).getStatus());
  verifyNoInteractions(asistencias);
 }
 @Test void alumnoSinInscripcionOCanceladoNoRegistra(){
  var q=service.crear(datos(dia));
  var ex=mock(feign.FeignException.class);when(ex.status()).thenReturn(404);
  doThrow(ex).when(inscripciones).buscar(1L,2L,1L);
  assertEquals(HttpStatus.UNPROCESSABLE_ENTITY,assertThrows(ApiException.class,()->service.validarYUsar(scan(q.token(),2L))).getStatus());
  doReturn(new InscripcionClient.Inscripcion(12L,1L,2L,"CANCELADO",false,1L)).when(inscripciones).buscar(1L,2L,1L);
  assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->service.validarYUsar(scan(q.token(),2L))).getStatus());
  verifyNoInteractions(asistencias);
 }
 @Test void estudianteInactivoYEventoCanceladoSeRechazan(){
  var q=service.crear(datos(dia));when(usuarios.obtener(2L)).thenReturn(new UsuarioClient.Usuario(2L,"ESTUDIANTE",false));
  assertEquals(HttpStatus.UNPROCESSABLE_ENTITY,assertThrows(ApiException.class,()->service.validarYUsar(scan(q.token(),2L))).getStatus());
  when(eventos.obtener(1L)).thenReturn(new EventoClient.Evento(1L,false));
  assertEquals(HttpStatus.CONFLICT,assertThrows(ApiException.class,()->service.validarYUsar(scan(q.token(),3L))).getStatus());
 }
 @Test void asistenciaCaidaDevuelve503YPermiteReintentar(){
  var q=service.crear(datos(dia));var ex=mock(feign.FeignException.class);when(ex.status()).thenReturn(503);
  doThrow(ex).when(asistencias).registrar(any());
  assertEquals(HttpStatus.SERVICE_UNAVAILABLE,assertThrows(ApiException.class,()->service.validarYUsar(scan(q.token(),2L))).getStatus());
  assertEquals(0,registradas.size());
 }
 @Test void datosDeOtroEventoEnInscripcionSeRechazan(){
  var q=service.crear(datos(dia));
  when(inscripciones.buscar(1L,2L,1L)).thenReturn(new InscripcionClient.Inscripcion(12L,99L,2L,"INSCRITO",false,1L));
  assertEquals(HttpStatus.BAD_GATEWAY,assertThrows(ApiException.class,()->service.validarYUsar(scan(q.token(),2L))).getStatus());
 }
 @Test void httpNuevoContratoRechazaModeloAnterior()throws Exception{
  mvc.perform(post("/api/qr").contentType(MediaType.APPLICATION_JSON).content("{\"inscripcionId\":20}")).andExpect(status().isBadRequest());
  mvc.perform(post("/api/qr").contentType(MediaType.APPLICATION_JSON).content("{\"agendaId\":1,\"fechaEvento\":\"2026-09-01\"}"))
    .andExpect(status().isCreated()).andExpect(jsonPath("$.codigoQr.eventoId").value(1));
 }
 @Test void escanearImagenRegistraEnAsistencia()throws Exception{
  var q=service.crear(datos(dia));
  var file=new org.springframework.mock.web.MockMultipartFile("imagen","qr.png","image/png",service.obtenerImagen(q.codigoQr().getId()));
  mvc.perform(multipart("/api/qr/escanear").file(file).param("estudianteId","2"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.asistio").value(true)).andExpect(jsonPath("$.registradaAhora").value(true));
  mvc.perform(multipart("/api/qr/escanear").file(file).param("estudianteId","2"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.registradaAhora").value(false));
  assertEquals(1,registradas.size());
 }
 @Test void imagenInvalidaNoRegistra()throws Exception{
  var file=new org.springframework.mock.web.MockMultipartFile("imagen","foto.png","image/png",new byte[]{1,2,3});
  mvc.perform(multipart("/api/qr/escanear").file(file).param("estudianteId","2")).andExpect(status().isBadRequest());
  verifyNoInteractions(asistencias);
 }
 @Test void imagenAlumnoEnEsperaNoRegistra()throws Exception{
  var q=service.crear(datos(dia));
  when(inscripciones.buscar(1L,2L,1L)).thenReturn(new InscripcionClient.Inscripcion(12L,1L,2L,"EN_LISTA_ESPERA",false,1L));
  var file=new org.springframework.mock.web.MockMultipartFile("imagen","qr.png","image/png",service.obtenerImagen(q.codigoQr().getId()));
  mvc.perform(multipart("/api/qr/escanear").file(file).param("estudianteId","2")).andExpect(status().isConflict());
  verifyNoInteractions(asistencias);
 }
 @Test void enlaceOpcionalAbrePaginaYConservaValidacion()throws Exception{
  var generador=context.getBean(com.eventoitchqr.service.implement.GeneradorQr.class);
  var lector=context.getBean(com.eventoitchqr.service.implement.LectorQr.class);
  org.springframework.test.util.ReflectionTestUtils.setField(generador,"urlEscaneo","http://localhost:9093/escanear.html");
  try {
   var q=service.crear(datos(dia));
   var bytes=service.obtenerImagen(q.codigoQr().getId());
   var imagen=ImageIO.read(new ByteArrayInputStream(bytes));
   var contenido=new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(imagen)))).getText();
   assertEquals("http://localhost:9093/escanear.html?token="+q.token(),contenido);
   assertEquals(q.token(),lector.token(contenido));
   mvc.perform(multipart("/api/qr/escanear").file(new org.springframework.mock.web.MockMultipartFile("imagen","qr.png","image/png",bytes)).param("estudianteId","2"))
    .andExpect(status().isOk()).andExpect(jsonPath("$.asistio").value(true));
  } finally { org.springframework.test.util.ReflectionTestUtils.setField(generador,"urlEscaneo",""); }
 }
 @Test void lectorLeeImagenesGeneradasConDistintosTokensAleatorios(){
  var generador=context.getBean(com.eventoitchqr.service.implement.GeneradorQr.class);
  var lector=context.getBean(com.eventoitchqr.service.implement.LectorQr.class);
  for(int n=0;n<60;n++){
   var g=generador.generar();
   var bytes=Base64.getDecoder().decode(g.imagen().substring(com.eventoitchqr.service.implement.GeneradorQr.PREFIJO_IMAGEN.length()));
   assertEquals(g.token(),lector.leer(new org.springframework.mock.web.MockMultipartFile("imagen","qr.png","image/png",bytes)));
  }
 }
 @Test void paginaDePruebaDisponible()throws Exception{
  mvc.perform(get("/escanear.html")).andExpect(status().isOk());
 }
 @Test void httpScanRequiereAlumno()throws Exception{
  var q=service.crear(datos(dia));
  mvc.perform(post("/api/qr/validar").contentType(MediaType.APPLICATION_JSON).content("{\"token\":\""+q.token()+"\"}")).andExpect(status().isBadRequest());
  mvc.perform(post("/api/qr/validar").contentType(MediaType.APPLICATION_JSON).content("{\"token\":\""+q.token()+"\",\"estudianteId\":2}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.asistio").value(true));
 }
 @Test void unQrDiarioRegistraPorSeparadoLasDosSesionesDelDia() {
  var tarde=new AgendaClient.Sesion(99L,1L,1L,3L,dia,LocalTime.of(15,0),LocalTime.of(16,0),"RESERVADO");
  when(agenda.sesiones(1L)).thenReturn(List.of(sesion(dia),tarde));
  var qr=service.crear(datos(dia));
  reloj(dia,10,15);
  var manana=service.validarYUsar(scan(qr.token(),2L));
  reloj(dia,15,15);
  var segunda=service.validarYUsar(scan(qr.token(),2L));
  assertNotEquals(manana.sesionId(),segunda.sesionId());
  assertTrue(segunda.registradaAhora());
  assertFalse(service.validarYUsar(scan(qr.token(),2L)).registradaAhora());
  assertEquals(2,registradas.size());
 }

}

