package com.eventoitch.notificaciones.seguridad;
@org.springframework.web.bind.annotation.RestControllerAdvice
@org.springframework.core.annotation.Order(org.springframework.core.Ordered.HIGHEST_PRECEDENCE)
public class ErroresSeguridad {
 @org.springframework.web.bind.annotation.ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
 public org.springframework.http.ResponseEntity<java.util.Map<String,String>> prohibido(){
  return org.springframework.http.ResponseEntity.status(403).body(java.util.Map.of("mensaje","No tienes permiso para acceder a este recurso"));
 }
 @org.springframework.web.bind.annotation.ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
 public org.springframework.http.ResponseEntity<java.util.Map<String,String>> estado(org.springframework.web.server.ResponseStatusException ex){
  return org.springframework.http.ResponseEntity.status(ex.getStatusCode()).body(java.util.Map.of("mensaje",ex.getReason()==null?"Solicitud rechazada":ex.getReason()));
 }}
