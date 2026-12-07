package eventoitch.usuarios.security;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import java.util.List;
import java.util.Set;
import feign.RequestInterceptor;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.client.JdkClientHttpRequestFactory;

@Configuration(proxyBeanMethods=false)
public class SeguridadInternaConfig {
    private static final Set<String> SERVICIOS_INTERNOS=Set.of("asistencia","constancias","eventoitch-autenticacion","eventoitch-categorias","eventoitch-clima","eventoitch-espacios","eventoitch-eventos","eventoitch-notificaciones","eventoitch-reportes","eventoitch-usuarios","eventoitchAgenda2","eventoitchInscripciones2","eventoitchQr2");
    @Bean
    JwtDecoder localJwtDecoder(JwtUsuarios usuarios,TokenInternoService internos) {
        return token->{
            try{return usuarios.validar(token);}catch(JwtException usuarioInvalido){return internos.decoder().decode(token);}
        };
    }
    @Bean
    JwtAuthenticationConverter autoridadesJwt() {
        var converter=new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            if("service".equals(jwt.getClaimAsString("token_use")))
                return List.of(new SimpleGrantedAuthority("SERVICE_INTERNO"));
            return jwt.getClaimAsStringList("roles").stream()
                .map(rol -> (org.springframework.security.core.GrantedAuthority)new SimpleGrantedAuthority(rol)).toList();
        });
        return converter;
    }
    @Bean
    RequestInterceptor jwtInternoFeign(TokenInternoService tokens) {
        return template->{if(SERVICIOS_INTERNOS.contains(template.feignTarget().name())){
            template.removeHeader(HttpHeaders.AUTHORIZATION);
            template.header(HttpHeaders.AUTHORIZATION,"Bearer "+tokens.obtenerToken());
        }};
    }
    @Bean
    @LoadBalanced
    RestTemplate seguridadHttp(
            @Value("${seguridad.http.connect-timeout-ms}") long connectMs,
            @Value("${seguridad.http.read-timeout-ms}") long readMs) {
        if(connectMs<=0 || readMs<=0)throw new IllegalArgumentException("Los tiempos de espera HTTP deben ser positivos");
        var factory=new JdkClientHttpRequestFactory(java.net.http.HttpClient.newBuilder().connectTimeout(Duration.ofMillis(connectMs)).build());
        factory.setReadTimeout(Duration.ofMillis(readMs));
        return new RestTemplate(factory);
    }
    @Bean
    SecurityFilterChain seguridadHttpChain(HttpSecurity http,JwtDecoder localJwtDecoder,
            JwtAuthenticationConverter autoridadesJwt,AccesoRecursos acceso) throws Exception {
        var paths=PathPatternRequestMatcher.withDefaults();
        http.cors(Customizer.withDefaults()).csrf(csrf->csrf.disable())
            .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .requestCache(c->c.disable()).formLogin(f->f.disable()).httpBasic(b->b.disable()).logout(l->l.disable())
            .authorizeHttpRequests(auth->auth
                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                .requestMatchers(paths.matcher("/actuator/health"),paths.matcher("/actuator/health/**")).permitAll()
                .requestMatchers(org.springframework.web.cors.CorsUtils::isPreFlightRequest).permitAll()
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/usuarios/internal/{id:-?[0-9]+}"), paths.matcher(HttpMethod.HEAD, "/api/usuarios/internal/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of(),"comun",true)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/usuarios/admin-base"), paths.matcher(HttpMethod.HEAD, "/api/usuarios/admin-base")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of(),"comun",true)))
                .requestMatchers(paths.matcher(HttpMethod.PUT, "/api/usuarios/{id:-?[0-9]+}/organizador")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/usuarios/email/{email}"), paths.matcher(HttpMethod.HEAD, "/api/usuarios/email/{email}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/usuarios/nombre/{nombre}"), paths.matcher(HttpMethod.HEAD, "/api/usuarios/nombre/{nombre}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/usuarios/telefono/{telefono}"), paths.matcher(HttpMethod.HEAD, "/api/usuarios/telefono/{telefono}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/docentes/{id:-?[0-9]+}"), paths.matcher(HttpMethod.HEAD, "/api/docentes/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.PUT, "/api/docentes/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.DELETE, "/api/docentes/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/docentes/activos"), paths.matcher(HttpMethod.HEAD, "/api/docentes/activos")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/estudiantes/{id:-?[0-9]+}"), paths.matcher(HttpMethod.HEAD, "/api/estudiantes/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.PUT, "/api/estudiantes/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.DELETE, "/api/estudiantes/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/estudiantes/activos"), paths.matcher(HttpMethod.HEAD, "/api/estudiantes/activos")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/usuarios/{id:-?[0-9]+}"), paths.matcher(HttpMethod.HEAD, "/api/usuarios/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.PUT, "/api/usuarios/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.DELETE, "/api/usuarios/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/usuarios/activos"), paths.matcher(HttpMethod.HEAD, "/api/usuarios/activos")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.POST, "/api/docentes")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/docentes"), paths.matcher(HttpMethod.HEAD, "/api/docentes")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.POST, "/api/estudiantes")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/estudiantes"), paths.matcher(HttpMethod.HEAD, "/api/estudiantes")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.POST, "/api/usuarios")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/usuarios"), paths.matcher(HttpMethod.HEAD, "/api/usuarios")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/usuarios/organizadores/{id:-?[0-9]+}"), paths.matcher(HttpMethod.HEAD, "/api/usuarios/organizadores/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","ESTUDIANTE_ORGANIZADOR"),"comun",true)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/usuarios/organizadores"), paths.matcher(HttpMethod.HEAD, "/api/usuarios/organizadores")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","ESTUDIANTE_ORGANIZADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/docentes/me"), paths.matcher(HttpMethod.HEAD, "/api/docentes/me")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","DOCENTE"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/estudiantes/me"), paths.matcher(HttpMethod.HEAD, "/api/estudiantes/me")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","ESTUDIANTE_ORGANIZADOR","ESTUDIANTE"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.PUT, "/api/usuarios/{id:-?[0-9]+}/foto")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","ESTUDIANTE_ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO","USUARIO"),"propio",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/usuarios/{id:-?[0-9]+}/foto"), paths.matcher(HttpMethod.HEAD, "/api/usuarios/{id:-?[0-9]+}/foto")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","ESTUDIANTE_ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO","USUARIO"),"propio",false)))
                .requestMatchers(paths.matcher(HttpMethod.DELETE, "/api/usuarios/{id:-?[0-9]+}/foto")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","ESTUDIANTE_ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO","USUARIO"),"propio",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/usuarios/me"), paths.matcher(HttpMethod.HEAD, "/api/usuarios/me")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","ESTUDIANTE_ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO","USUARIO"),"comun",false)))
                .anyRequest().denyAll())
            .oauth2ResourceServer(o->o.jwt(j->j.decoder(localJwtDecoder).jwtAuthenticationConverter(autoridadesJwt)))
            .exceptionHandling(e->e.accessDeniedHandler((request,response,error)->{
                Object status=request.getAttribute("seguridad.errorStatus");
                response.sendError(status instanceof Integer codigo?codigo:403);
            }));
        return http.build();
    }
    private static boolean permitir(Authentication authentication,RequestAuthorizationContext context,
            AccesoRecursos acceso,List<String> roles,String ambito,boolean interno) {
        if(authentication==null || !authentication.isAuthenticated())return false;
        boolean servicio=authentication.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("SERVICE_INTERNO"));
        if(servicio)return interno;
        boolean autorizado=authentication.getAuthorities().stream().anyMatch(a->roles.contains(a.getAuthority().replaceFirst("^ROLE_","")));
        if(!autorizado)return false;
        try{return acceso.permite(ambito,context.getVariables(),context.getRequest());}
        catch(org.springframework.web.server.ResponseStatusException ex){
            context.getRequest().setAttribute("seguridad.errorStatus",ex.getStatusCode().value());return false;
        }
    }
}
