package com.eventoitch.notificaciones.client;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class UsuariosContratoJsonTest {
 @Test void admiteCamposAdicionalesSinCambiarLaIdentidadNiLaBaja()throws Exception{
  String json="""
   {"usuarioId":7,"nombre":"Ana","apellidos":"Lopez","email":"ana@example.invalid",
    "telefono":"1234567890","estatus":false,"categoriaUsuario":"Estudiante","campoFuturo":"valor"}
   """;
  var u=tools.jackson.databind.json.JsonMapper.builder().build().readValue(json,UsuariosApi.Usuario.class);
  assertEquals(7L,u.usuarioId());assertEquals("Estudiante",u.categoriaUsuario());assertFalse(u.estatus());
 }
}
