package eventoitch.autenticacion;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
import eventoitch.autenticacion.client.UsuarioClient;
import eventoitch.autenticacion.dto.response.UsuarioResponseDto;
import eventoitch.autenticacion.dto.request.LoginRequestDto;
import eventoitch.autenticacion.entity.*;
import eventoitch.autenticacion.repository.*;
import eventoitch.autenticacion.service.AutenticacionService;
@SpringBootTest(properties={"auth.admin.initialize=false","eureka.client.enabled=false",
 "spring.datasource.url=jdbc:h2:mem:autenticacion_segura;MODE=MySQL;DB_CLOSE_DELAY=-1",
 "spring.datasource.driver-class-name=org.h2.Driver","spring.datasource.username=sa","spring.datasource.password=",
 "spring.jpa.hibernate.ddl-auto=create-drop","spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
 "jwt.private-key-path=target/test-keys/private.pem","jwt.public-key-path=target/test-keys/public.pem",
 "auth.services.agenda.secret=secreto-exclusivo-para-pruebas-123456789",
 "auth.services.reportes.secret=secreto-reportes-para-pruebas-123456789"})
class AutenticacionSeguridadTest {
 @Autowired WebApplicationContext ctx;
 @Autowired AutenticacionRepository cuentas;
 @Autowired AutenticacionRolRepository relaciones;
 @Autowired RolRepository roles;
 @Autowired PasswordEncoder passwords;
 @Autowired AutenticacionService servicio;
 @Autowired JwtDecoder decoder;
 @MockitoBean UsuarioClient usuarios;
 MockMvc mvc;
 @BeforeEach void preparar(){
  mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(ctx).apply(springSecurity()).build();
  relaciones.deleteAll();cuentas.deleteAll();roles.deleteAll();
 }
 @Test void registroNoPermiteApropiarseDeUsuarioId()throws Exception{
  mvc.perform(post("/api/autenticaciones").contentType("application/json")
   .content("{\"usuarioId\":7,\"username\":\"intruso\",\"password\":\"password123\"}")).andExpect(status().isUnauthorized());
 }
 @Test void servicioRequiereSuSecreto()throws Exception{
  mvc.perform(post("/api/autenticaciones/servicios/token").contentType("application/x-www-form-urlencoded")
   .param("grant_type","client_credentials").header("Authorization","Basic "+Base64.getEncoder().encodeToString("agenda:incorrecto".getBytes())))
   .andExpect(status().isUnauthorized());
 }
 @Test void identidadServicioNoIncluyeUsuarioNiAdministrador()throws Exception{
  var result=mvc.perform(post("/api/autenticaciones/servicios/token").contentType("application/x-www-form-urlencoded")
   .param("grant_type","client_credentials").header("Authorization","Basic "+Base64.getEncoder().encodeToString(
    "agenda:secreto-exclusivo-para-pruebas-123456789".getBytes()))).andExpect(status().isOk())
    .andExpect(header().string("Cache-Control","no-store")).andReturn().getResponse().getContentAsString();
  // Parseo JSON independiente de Jackson 2/3.
  var matcher=java.util.regex.Pattern.compile("\"access_token\"\\s*:\\s*\"([^\"]+)\"").matcher(result);assertTrue(matcher.find());
  var jwt=decoder.decode(matcher.group(1));assertEquals(List.of("SERVICE_AGENDA"),jwt.getClaimAsStringList("roles"));
  assertNull(jwt.getClaim("usuarioId"));assertEquals("service",jwt.getClaimAsString("tipo"));
 }
 @Test void autenticacionEmiteIdentidadParaReportes()throws Exception{
  var result=mvc.perform(post("/api/autenticaciones/servicios/token").contentType("application/x-www-form-urlencoded")
   .param("grant_type","client_credentials").header("Authorization","Basic "+Base64.getEncoder().encodeToString(
    "reportes:secreto-reportes-para-pruebas-123456789".getBytes()))).andExpect(status().isOk())
    .andReturn().getResponse().getContentAsString();
  var matcher=java.util.regex.Pattern.compile("\"access_token\"\\s*:\\s*\"([^\"]+)\"").matcher(result);assertTrue(matcher.find());
  var jwt=decoder.decode(matcher.group(1));assertEquals(List.of("SERVICE_REPORTES"),jwt.getClaimAsStringList("roles"));
  assertEquals("reportes",jwt.getSubject());assertEquals("service",jwt.getClaimAsString("tipo"));
 }
 private LoginRequestDto credenciales(){
  var c=new Autenticacion(null,7L,"alumno",passwords.encode("password123"),null,new ArrayList<>());
  c=cuentas.save(c);var rol=roles.save(new Rol(null,"ROLE_ESTUDIANTE","Alumno",true,new ArrayList<>()));
  relaciones.save(new AutenticacionRol(new AutenticacionRolId(c.getId(),rol.getId()),c,rol));
  var u=new UsuarioResponseDto();u.setUsuarioId(7L);u.setEstatus(true);u.setCategoriaUsuario("Estudiante");
  when(usuarios.buscarUsuarioPorId(7L)).thenReturn(u);
  var dto=new LoginRequestDto();dto.setUsername("alumno");dto.setPassword("password123");return dto;
 }
 @Test void loginIncluyeIdentidadYRolesParaReact(){
  var dto=credenciales();var r=servicio.iniciarSesion(dto);var j=decoder.decode(r.getToken());
  assertEquals(7L,r.getUsuarioId());assertEquals(List.of("ROLE_ESTUDIANTE"),r.getRoles());
  assertEquals(7L,((Number)j.getClaim("usuarioId")).longValue());
 }
 @Test void contrasenaIncorrectaNoGeneraToken(){
  var dto=credenciales();dto.setPassword("incorrecta");
  var ex=assertThrows(org.springframework.web.server.ResponseStatusException.class,()->servicio.iniciarSesion(dto));
  assertEquals(401,ex.getStatusCode().value());
 }
 @Test void usuarioInactivoNoIniciaSesion(){
  var dto=credenciales();var u=new UsuarioResponseDto();u.setUsuarioId(7L);u.setEstatus(false);
  when(usuarios.buscarUsuarioPorId(7L)).thenReturn(u);
  var ex=assertThrows(org.springframework.web.server.ResponseStatusException.class,()->servicio.iniciarSesion(dto));
  assertEquals(403,ex.getStatusCode().value());
 }
}
