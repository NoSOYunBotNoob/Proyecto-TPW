package com.eventoitch.notificaciones.security;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

/** Comprobaciones de propietario separadas del rol; nunca confia en IDs del cliente. */
@Component
public class AccesoRecursos {
    private final String servicio;
    private final ObjectProvider<DataSource> datasource;
    private final RestTemplate http;
    private final TokenInternoService tokens;
    public AccesoRecursos(@Value("${spring.application.name}") String servicio,ObjectProvider<DataSource> datasource,
            @Qualifier("seguridadHttp") RestTemplate http, TokenInternoService tokens) {
        this.servicio=servicio;this.datasource=datasource;this.http=http;this.tokens=tokens;
    }
    public boolean permite(String ambito, Map<String,String> variables,HttpServletRequest request) {
        if(Identidad.administrador()) return true;
        Long id=numero(variables.get("id"));
        Long estudiante=primero(variables,"estudianteId","idEstudiante");
        Long evento=primero(variables,"eventoId","idEvento");
        return switch(ambito) {
            case "comun", "cuerpo" -> true; // El cuerpo se verifica en el controlador, antes del servicio.
            case "propio" -> Identidad.usuarioId().equals(id!=null?id:numero(variables.get("usuarioId")));
            case "estudiante" -> Identidad.docente() || Identidad.usuarioId().equals(estudiante);
            case "estudianteColeccion" -> Identidad.organizador() || Identidad.usuarioId().equals(estudiante);
            case "reporteEstudiante" -> Identidad.docente() || Identidad.usuarioId().equals(estudiante)
                || eventoPropio(numero(request.getParameter("eventoId"))) && participa(numero(request.getParameter("eventoId")),estudiante,null,false);
            case "evento" -> eventoPropio(evento!=null?evento:id);
            case "agenda" -> eventoPropio(localId("SELECT evento_id FROM agenda WHERE id=?",id));
            case "sesion" -> eventoPropio(localId("SELECT evento_id FROM agenda_sesiones WHERE id=?",id));
            case "recurso" -> recurso(id,request.getMethod().equals("GET") || request.getMethod().equals("HEAD"),request.getMethod());
            case "coleccion" -> true; // Respuestas filtradas antes de serializar; tambien PDF usa fuentes filtradas.
            case "qrEvento" -> qrEvento(evento,null);
            case "qrAgenda" -> qrEvento(numero(remoto("eventoitchAgenda2","/api/agenda/"+variables.get("agendaId")).get("eventoId")),numero(variables.get("agendaId")));
            case "asistenciaEvento" -> Identidad.docente() || eventoPropio(evento) || Identidad.usuarioId().equals(estudiante);
            case "inscripcionEstudiante" -> Identidad.usuarioId().equals(estudiante);
            case "inscripcionBuscar" -> Identidad.usuarioId().equals(numero(request.getParameter("estudianteId")))
                || eventoPropio(numero(request.getParameter("eventoId")));
            case "inscripcionEvento" -> eventoPropio(evento);
            case "qrEscaneo" -> Identidad.usuarioId().equals(numero(request.getParameter("estudianteId")));
            case "climaEvento" -> eventoPropio(evento);
            case "evaluacion" -> eventoPropio(localId("SELECT evento_id FROM evaluaciones_sesion WHERE id=?",id));
            case "notificacionEnvio" -> eventoPropio(localId("SELECT evento_id FROM notificaciones WHERE id=?",id));
            default -> false;
        };
    }
    public boolean eventoPropio(Long eventoId) {
        if(Identidad.administrador()) return true;
        if(!Identidad.organizador() || eventoId==null) return false;
        Long propietario="eventoitch-eventos".equals(servicio)
            ? localId("SELECT organizadorId FROM evento WHERE id=?",eventoId)
            : numero(remoto("eventoitch-eventos","/api/evento/"+eventoId).get("organizadorId"));
        return Identidad.usuarioId().equals(propietario);
    }
    private boolean recurso(Long id,boolean lectura,String metodo) {
        if(id==null)return false;
        return switch(servicio) {
            case "eventoitch-eventos" -> eventoPropio(id);
            case "eventoitchInscripciones2" -> (lectura || !"PUT".equals(metodo)) &&
                    Identidad.usuarioId().equals(localId("SELECT estudiante_id FROM inscripciones WHERE id=?",id))
                || eventoPropio(localId("SELECT evento_id FROM inscripciones WHERE id=?",id));
            case "asistencia" -> lectura && (Identidad.docente() || Identidad.usuarioId().equals(localId("SELECT idEstudiante FROM asistencia WHERE id=?",id)))
                || eventoPropio(localId("SELECT idEvento FROM asistencia WHERE id=?",id));
            case "constancias" -> lectura && Identidad.usuarioId().equals(localId("SELECT idEstudiante FROM constancias WHERE id=?",id))
                || eventoPropio(localId("SELECT idEvento FROM constancias WHERE id=?",id));
            case "eventoitch-notificaciones" -> Identidad.usuarioId().equals(localId("SELECT usuario_id FROM notificaciones WHERE id=?",id));
            case "eventoitchQr2" -> lectura ? qrEvento(localId("SELECT evento_id FROM codigos_qr_evento WHERE id=?",id),localId("SELECT agenda_id FROM codigos_qr_evento WHERE id=?",id))
                : eventoPropio(localId("SELECT evento_id FROM codigos_qr_evento WHERE id=?",id));
            case "eventoitch-clima" -> eventoPropio(localId("SELECT evento_id FROM consultas_clima WHERE id=?",id));
            default -> false;
        };
    }
    public void validarCuerpo(Object cuerpo) {
        if(Identidad.interno() || Identidad.administrador())return;
        Long evento=id(cuerpo,"eventoId","idEvento");
        Long estudiante=id(cuerpo,"estudianteId","idEstudiante");
        switch(servicio) {
            case "eventoitch-eventos" -> {
                Long organizador=id(cuerpo,"organizadorId");
                if(organizador!=null && !Identidad.usuarioId().equals(organizador))denegar();
                if(peticion().getMethod().equals("POST") && organizador==null)denegar();
            }
            case "eventoitchAgenda2", "asistencia", "constancias", "eventoitch-clima" -> {
                // Los cuerpos de cambios parciales carecen de evento: ya se autorizo el recurso de ruta.
                if(evento!=null && !eventoPropio(evento))denegar();
                if(peticion().getMethod().equals("POST") && evento==null)denegar();
                Long agenda=id(cuerpo,"agendaId");
                if(agenda!=null && !eventoPropio(numero(remoto("eventoitchAgenda2","/api/agenda/"+agenda).get("eventoId"))))denegar();
            }
            case "eventoitchInscripciones2" -> {
                if(estudiante==null)denegar();
                boolean propia=Identidad.usuarioId().equals(estudiante);
                if(!propia && !eventoPropio(evento))denegar();
                if(peticion().getMethod().equals("PUT") && !eventoPropio(evento))denegar();
            }
            case "eventoitchQr2" -> {
                if(peticion().getRequestURI().endsWith("/validar")) {
                    if(!Identidad.usuarioId().equals(estudiante))denegar();
                } else if(evento==null || !eventoPropio(evento))denegar();
            }
            case "eventoitch-notificaciones" -> {
                if(peticion().getRequestURI().endsWith("/enviar-correo")) {
                    String[] partes=peticion().getRequestURI().split("/");
                    Long notificacion=numero(partes[partes.length-2]);
                    Long destinatario=localId("SELECT usuario_id FROM notificaciones WHERE id=?",notificacion);
                    Object correo=remoto("eventoitch-usuarios","/api/usuarios/internal/"+destinatario).get("email");
                    Object solicitado=valor(cuerpo,"correoDestinatario");
                    if(correo==null || solicitado==null || !correo.toString().equalsIgnoreCase(solicitado.toString()))denegar();
                    break;
                }
                Long destinatario=id(cuerpo,"usuarioId");
                if(evento==null || destinatario==null || !eventoPropio(evento))denegar();
                Object respuesta=remotoObjeto("eventoitchInscripciones2","/api/inscripciones?eventoId="+evento+"&estudianteId="+destinatario,List.class);
                if(!(respuesta instanceof List<?> inscritos) || inscritos.stream().noneMatch(i->"INSCRITO".equals(valor(i,"estado"))))denegar();
            }
            default -> { }
        }
    }
    public <T> List<T> filtrar(List<T> lista) {
        if(Identidad.interno() || Identidad.administrador())return lista;
        return lista.stream().filter(this::visible).toList();
    }
    private boolean visible(Object fila) {
        Long evento=id(fila,"eventoId","idEvento");
        Long estudiante=id(fila,"estudianteId","idEstudiante");
        return switch(servicio) {
            case "asistencia" -> Identidad.docente() || Identidad.usuarioId().equals(estudiante) || eventoPropio(evento);
            case "constancias", "eventoitchInscripciones2" -> Identidad.usuarioId().equals(estudiante) || eventoPropio(evento);
            case "eventoitchQr2" -> qrEvento(evento,id(fila,"agendaId"));
            case "eventoitch-notificaciones" -> Identidad.usuarioId().equals(id(fila,"usuarioId"));
            case "eventoitch-clima" -> eventoPropio(evento);
            case "eventoitchAgenda2" -> {
                String ruta=peticion().getRequestURI();
                boolean operativa=ruta.endsWith("/avisos") || ruta.endsWith("/evaluaciones-clima") || ruta.endsWith("/qr/pendientes");
                if(evento==null && operativa && id(fila,"sesionId")!=null)
                    evento=localId("SELECT evento_id FROM agenda_sesiones WHERE id=?",id(fila,"sesionId"));
                yield !operativa || eventoPropio(evento);
            }
            default -> true;
        };
    }
    public boolean eventoReporte(Long eventoId, Long organizadorId) {
        if(Identidad.administrador() || Identidad.docente())return true;
        String ruta=peticion().getRequestURI();
        if(ruta.contains("/estudiantes/")) {
            String[] partes=ruta.split("/");
            for(int i=0;i<partes.length-1;i++)if(partes[i].equals("estudiantes") && Identidad.usuarioId().equals(numero(partes[i+1])))return true;
        }
        return Identidad.organizador() && Identidad.usuarioId().equals(organizadorId);
    }
    private boolean qrEvento(Long evento,Long agenda) {
        if(eventoPropio(evento))return true;
        if(!Identidad.rol("ESTUDIANTE") || evento==null)return false;
        return participa(evento,Identidad.usuarioId(),agenda,true);
    }
    private boolean participa(Long evento,Long estudiante,Long agenda,boolean confirmada) {
        if(evento==null || estudiante==null)return false;
        Object body=remotoObjeto("eventoitchInscripciones2","/api/inscripciones?eventoId="+evento+"&estudianteId="+estudiante,List.class);
        if(!(body instanceof List<?> filas))return false;
        return filas.stream().anyMatch(f->(!confirmada || "INSCRITO".equals(valor(f,"estado"))) && (agenda==null || agenda.equals(id(f,"agendaId"))));
    }
    @SuppressWarnings("unchecked")
    private Map<String,Object> remoto(String servicio,String ruta) { return (Map<String,Object>)remotoObjeto(servicio,ruta,Map.class); }
    private Object remotoObjeto(String servicio,String ruta,Class<?> tipo) {
        var attributes=RequestContextHolder.getRequestAttributes();
        String cacheKey="seguridad.recurso:"+servicio+ruta;
        if(attributes!=null){Object cached=attributes.getAttribute(cacheKey,org.springframework.web.context.request.RequestAttributes.SCOPE_REQUEST);if(cached!=null)return cached;}
        var headers=new HttpHeaders();headers.setBearerAuth(tokens.obtenerToken());
        try {
            Object result=http.exchange("http://"+servicio+ruta,HttpMethod.GET,new HttpEntity<>(headers),tipo).getBody();
            if(attributes!=null && result!=null)attributes.setAttribute(cacheKey,result,org.springframework.web.context.request.RequestAttributes.SCOPE_REQUEST);
            return result;
        }
        catch(RestClientException ex) { throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"No fue posible comprobar el alcance del recurso"); }
    }
    private Long localId(String sql,Long id) {
        if(id==null)return null;
        DataSource ds=datasource.getIfAvailable();
        if(ds==null)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"No hay acceso al recurso local");
        try(var c=ds.getConnection();var q=c.prepareStatement(sql)) {
            q.setLong(1,id);
            try(var r=q.executeQuery()){if(!r.next())return null;long value=r.getLong(1);return r.wasNull()?null:value;}
        }catch(SQLException ex){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"No fue posible comprobar el recurso local");}
    }
    private static Long primero(Map<String,String> variables,String a,String b){Long id=numero(variables.get(a));return id!=null?id:numero(variables.get(b));}
    private static Long numero(Object v){try{return v==null?null:Long.valueOf(v.toString());}catch(NumberFormatException e){return null;}}
    private static Object valor(Object obj,String name) {
        if(obj instanceof Map<?,?> map)return map.get(name);
        for(String method:List.of("get"+Character.toUpperCase(name.charAt(0))+name.substring(1),name)) {
            try{return obj.getClass().getMethod(method).invoke(obj);}catch(ReflectiveOperationException ignored){}
        }
        try{return obj.getClass().getField(name).get(obj);}catch(ReflectiveOperationException ignored){return null;}
    }
    private static Long id(Object obj,String... names){for(String name:names){Long id=numero(valor(obj,name));if(id!=null)return id;}return null;}
    private static HttpServletRequest peticion(){return ((ServletRequestAttributes)RequestContextHolder.currentRequestAttributes()).getRequest();}
    private static void denegar(){throw new AccessDeniedException("Operacion fuera del alcance del usuario");}
}
