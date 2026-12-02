package com.eventoitch;
import com.eventoitch.controller.InscripcionController;
import com.eventoitch.service.InscripcionService;
import com.eventoitch.exception.ApiException;
import org.junit.jupiter.api.*;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class OrdenFechaControllerTest {
 @AfterEach void limpiar(){SecurityContextHolder.clearContext();}
 @Test void ordenaAntesDePaginarYRechazaOrdenesInvalidos(){
  SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("admin","",List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
  var service=mock(InscripcionService.class);var controller=new InscripcionController(service);
  controller.listar(null,null,null,null,1,10,"desc");
  var capture=org.mockito.ArgumentCaptor.forClass(Pageable.class);
  verify(service).listar(isNull(),isNull(),isNull(),isNull(),capture.capture());
  assertEquals(1,capture.getValue().getPageNumber());
  assertTrue(capture.getValue().getSort().getOrderFor("fechaInscripcion").isDescending());
  assertTrue(capture.getValue().getSort().getOrderFor("id").isDescending());
  assertThrows(ApiException.class,()->controller.listar(null,null,null,null,0,10,"otro"));
 }
}
