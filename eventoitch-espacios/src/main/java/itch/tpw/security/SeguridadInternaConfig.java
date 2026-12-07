package itch.tpw.security;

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
                .requestMatchers(paths.matcher(HttpMethod.PUT, "/api/espacio/{id:-?[0-9]+}/foto")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.PUT, "/api/espacio/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.DELETE, "/api/espacio/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.PUT, "/api/tipoEspacio/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.DELETE, "/api/tipoEspacio/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.POST, "/api/espacio")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.POST, "/api/tipoEspacio")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/espacio/{id:-?[0-9]+}/foto"), paths.matcher(HttpMethod.HEAD, "/api/espacio/{id:-?[0-9]+}/foto")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","ESTUDIANTE_ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/espacio/buscar/estado"), paths.matcher(HttpMethod.HEAD, "/api/espacio/buscar/estado")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","ESTUDIANTE_ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/espacio/buscar/estatus"), paths.matcher(HttpMethod.HEAD, "/api/espacio/buscar/estatus")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","ESTUDIANTE_ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/espacio/buscar/tipo"), paths.matcher(HttpMethod.HEAD, "/api/espacio/buscar/tipo")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","ESTUDIANTE_ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/espacio/{id:-?[0-9]+}"), paths.matcher(HttpMethod.HEAD, "/api/espacio/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","ESTUDIANTE_ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"),"comun",true)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/espacio/buscar"), paths.matcher(HttpMethod.HEAD, "/api/espacio/buscar")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","ESTUDIANTE_ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"),"comun",true)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/tipoEspacio/{id:-?[0-9]+}"), paths.matcher(HttpMethod.HEAD, "/api/tipoEspacio/{id:-?[0-9]+}")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","ESTUDIANTE_ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/tipoEspacio/buscar"), paths.matcher(HttpMethod.HEAD, "/api/tipoEspacio/buscar")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","ESTUDIANTE_ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"),"comun",false)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/espacio"), paths.matcher(HttpMethod.HEAD, "/api/espacio")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","ESTUDIANTE_ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"),"comun",true)))
                .requestMatchers(paths.matcher(HttpMethod.GET, "/api/tipoEspacio"), paths.matcher(HttpMethod.HEAD, "/api/tipoEspacio")).access((a,c) -> new AuthorizationDecision(permitir(a.get(),c,acceso,List.of("ADMINISTRADOR","DOCENTE_ORGANIZADOR","ESTUDIANTE_ORGANIZADOR","DOCENTE","ESTUDIANTE","GENERAL_INVITADO"),"comun",false)))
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
