package itch.tpw;
import itch.tpw.client.*;
import itch.tpw.dto.client.UsuarioClientDto;
import itch.tpw.repository.UsuarioConsultaRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class OrganizadorRemotoTest {
 UsuarioClient usuarios=mock(UsuarioClient.class);
 PermisosUsuarioClient permisos=mock(PermisosUsuarioClient.class);
 UsuarioConsultaRepository consulta=new UsuarioConsultaRepository(usuarios,permisos);
 UsuarioClientDto usuario(boolean activo,String categoria){
  var u=new UsuarioClientDto();u.setUsuarioId(7L);u.setEstatus(activo);u.setCategoriaUsuario(categoria);return u;
 }
 @Test void laAutoridadProvieneDeAutenticacion(){
  when(usuarios.getUsuarioById(7L)).thenReturn(usuario(true,"General"));
  when(permisos.obtener(7L)).thenReturn(new PermisosUsuarioClient.Permisos(7L,List.of("ROLE_ORGANIZADOR")));
  assertTrue(consulta.existeOrganizadorActivo(7L));
 }
 @Test void laCategoriaNoConcedePermisos(){
  when(usuarios.getUsuarioById(7L)).thenReturn(usuario(true,"Organizador"));
  when(permisos.obtener(7L)).thenReturn(new PermisosUsuarioClient.Permisos(7L,List.of("ROLE_ESTUDIANTE")));
  assertFalse(consulta.existeOrganizadorActivo(7L));
 }
 @Test void usuarioInactivoNoEsOrganizador(){
  when(usuarios.getUsuarioById(7L)).thenReturn(usuario(false,"Organizador"));
  assertFalse(consulta.existeOrganizadorActivo(7L));verifyNoInteractions(permisos);
 }
 @Test void respuestaDeOtraIdentidadNoEsValida(){
  when(usuarios.getUsuarioById(7L)).thenReturn(usuario(true,"Organizador"));
  when(permisos.obtener(7L)).thenReturn(new PermisosUsuarioClient.Permisos(8L,List.of("ROLE_ADMIN")));
  assertFalse(consulta.existeOrganizadorActivo(7L));
 }
}
