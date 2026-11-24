# Red de Eureka

Este registro escucha en el puerto 9099. Para usarlo entre computadoras, crear o editar `.env` en esta carpeta:

```properties
INSTANCE_HOST=IP_LAN_DEL_EQUIPO_EUREKA
SERVER_PORT=9099
```

Reemplazar el texto por la IP real. Los compañeros configuran esa misma IP como `EUREKA_HOST` en sus propios proyectos y la IP de su equipo como `INSTANCE_HOST`. No hace falta configurar todos los destinos en cada cliente.

Ejecutar desde esta carpeta, que contiene `pom.xml`. Reiniciar al cambiar configuración. Comprobar desde otra computadora `http://IP_EUREKA:9099/actuator/health` y el panel `http://IP_EUREKA:9099/`. Revisar que las instancias publiquen sus IP LAN y no `localhost`.

La guía completa está en `CONFIGURACION-RED-EQUIPO.md`. El perfil `cloud` conserva la exigencia de `EUREKA_USER` y `EUREKA_PASSWORD`.
