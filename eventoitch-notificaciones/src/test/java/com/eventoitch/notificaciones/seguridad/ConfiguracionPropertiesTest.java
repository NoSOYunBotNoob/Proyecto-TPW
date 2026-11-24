package com.eventoitch.notificaciones.seguridad;
import java.nio.file.*;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ConfiguracionPropertiesTest {
 @Test void variablesDeConexionNoQuedanPartidas()throws Exception{
  var props=new Properties();try(var reader=Files.newBufferedReader(Path.of("src/main/resources/application.properties"))){props.load(reader);}
  assertFalse(props.containsKey("}"),"Existe un cierre de variable separado de su propiedad");
  for(String key:new String[]{"spring.datasource.url","spring.datasource.username","spring.datasource.password"}){
   String value=props.getProperty(key);assertNotNull(value,"Propiedad faltante: "+key);
   int pendientes=0;
   for(int n=0;n<value.length();n++){
    if(value.charAt(n)=='$' && n+1<value.length() && value.charAt(n+1)=='{'){pendientes++;n++;}
    else if(value.charAt(n)=='}' && pendientes>0)pendientes--;
   }
   assertEquals(0,pendientes,"Variable de entorno sin cerrar: "+key);
  }
 }
}
