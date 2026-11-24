package com.example.demo;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import static org.junit.jupiter.api.Assertions.*;
class SeguridadEurekaTest {
 SeguridadEureka config=new SeguridadEureka();
 MockEnvironment cloud(){var e=new MockEnvironment();e.setActiveProfiles("cloud");return e;}
 @Test void cloudNoPermiteRegistroSinCredenciales(){
  assertThrows(IllegalStateException.class,()->config.registroUsuarios("","",cloud()));
 }
 @Test void cloudRechazaPasswordCorto(){
  assertThrows(IllegalStateException.class,()->config.registroUsuarios("registro","corto",cloud()));
 }
 @Test void credencialesParcialesNoSonValidas(){
  assertThrows(IllegalStateException.class,()->config.registroUsuarios("registro","",new MockEnvironment()));
 }
 @Test void passwordDelRegistroSeAlmacenaComoHash(){
  var u=config.registroUsuarios("registro","password-solo-pruebas-123",cloud()).loadUserByUsername("registro");
  assertTrue(org.springframework.security.crypto.factory.PasswordEncoderFactories.createDelegatingPasswordEncoder()
   .matches("password-solo-pruebas-123",u.getPassword()));
  assertTrue(u.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_REGISTRY")));
 }
 @Test void localNoCreaCuentaAdministradorPredeterminada(){
  var users=config.registroUsuarios("","",new MockEnvironment());
  assertThrows(org.springframework.security.core.userdetails.UsernameNotFoundException.class,()->users.loadUserByUsername("admin"));
 }
}
