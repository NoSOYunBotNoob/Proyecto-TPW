package com.eventoitchagenda.seguridad;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import static org.junit.jupiter.api.Assertions.*;
class MatrizPermisosTest {
 boolean permite(String servicio,String rol,String metodo,String ruta){
  var q=new MockHttpServletRequest(metodo,ruta);
  return PoliticaAcceso.permite(servicio,new TestingAuthenticationToken("prueba","",rol),q);
 }
 @Test void serviciosSoloAccedenAlContratoAutorizado(){
  assertTrue(permite("clima","SERVICE_AGENDA","POST","/api/clima/evaluaciones"));
  assertFalse(permite("clima","SERVICE_QR","POST","/api/clima/evaluaciones"));
  assertTrue(permite("agenda","SERVICE_INSCRIPCIONES","PUT","/interno/agenda/1"));
  assertFalse(permite("agenda","SERVICE_AGENDA","PUT","/interno/agenda/1"));
  assertTrue(permite("notificaciones","SERVICE_INSCRIPCIONES","POST","/api/notificaciones/entregas"));
  assertFalse(permite("notificaciones","SERVICE_INSCRIPCIONES","GET","/api/notificaciones"));
 }
 @Test void rolesHumanosNoAccedenALosContratosInternos(){
  assertFalse(permite("usuarios","ROLE_ADMIN","GET","/api/usuarios/internal/7"));
  assertFalse(permite("inscripciones","ROLE_ADMIN","PUT","/api/inscripciones/coordinacion/agendas/1"));
  assertFalse(permite("eventos","ROLE_ESTUDIANTE","POST","/api/evento"));
 }
 @Test void catalogosSoloSeAdministranConRolAdministrador(){
  assertFalse(permite("categorias","ROLE_ORGANIZADOR","POST","/api/categoria"));
  assertFalse(permite("espacios","ROLE_DOCENTE","DELETE","/api/espacio/1"));
  assertTrue(permite("categorias","ROLE_ADMIN","POST","/api/categoria"));
 }
}
