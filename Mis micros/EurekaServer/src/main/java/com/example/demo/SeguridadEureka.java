package com.example.demo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
@Configuration
public class SeguridadEureka {
 @Bean UserDetailsService registroUsuarios(@Value("${EUREKA_USER:}")String user,@Value("${EUREKA_PASSWORD:}")String password,
  org.springframework.core.env.Environment env){
  boolean cloud=env.matchesProfiles("cloud");
  if(user.isBlank()!=password.isBlank() || cloud && (user.isBlank() || password.length()<16))
   throw new IllegalStateException("Configure EUREKA_USER y EUREKA_PASSWORD (minimo 16 caracteres en cloud)");
  var store=new InMemoryUserDetailsManager();
  if(!user.isBlank())store.createUser(User.withUsername(user).password("{bcrypt}"+new BCryptPasswordEncoder().encode(password)).roles("REGISTRY").build());
  return store;
 }
 @Bean SecurityFilterChain registroSeguridad(HttpSecurity h,@Value("${EUREKA_USER:}")String user)throws Exception{
  h.csrf(c->c.ignoringRequestMatchers("/eureka/**")).authorizeHttpRequests(a->{
   a.requestMatchers("/actuator/health","/error").permitAll();
   if(user.isBlank())a.anyRequest().permitAll();else a.anyRequest().authenticated();
  }).httpBasic(b->{});
  return h.build();
 }
}

