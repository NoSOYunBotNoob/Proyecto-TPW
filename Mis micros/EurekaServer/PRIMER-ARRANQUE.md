# Primer arranque de Eureka desde el repositorio

Entrar en esta carpeta, instalar el JDK indicado en `pom.xml` y configurar `JAVA_HOME`. Copiar `.env.example` a `.env` si no existe, indicar la IP LAN de este equipo en `INSTANCE_HOST` y el puerto en `SERVER_PORT` si se cambia 9099. Ejecutar `.\verificar-equipo.ps1` y `.\mvnw.cmd spring-boot:run`.

Importar `POSTMAN-EQUIPO.postman_collection.json`, cambiar `servicio_url` por `http://IP_EUREKA:9099` y consultar salud. Cada companero configura esa IP como `EUREKA_HOST` y anuncia su propia IP como `INSTANCE_HOST`. El perfil cloud requiere las credenciales del registro descritas en la guia de red.
