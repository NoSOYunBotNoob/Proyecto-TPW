# Publicar el frontend en Vercel

Repositorio de destino: `https://github.com/RANF117/front`, con esta carpeta en la raíz.

## Importación

1. Iniciar sesión en Vercel con la cuenta que tenga acceso a `RANF117/front`.
2. Elegir Add New → Project, buscar el repositorio e importar `front`.
3. Usar la rama `main`, Framework Preset **Vite**, Root Directory **./**, Build Command **npm run build**, Output Directory **dist**. La configuración también está declarada en `vercel.json`.
4. No agregar `GATEWAY_PROXY_TARGET` como variable de Vercel: esa variable se usa solo para Vite local. No cargar credenciales Eureka, de BD ni secretos JWT al frontend.
5. Pulsar Deploy cuando se quiera iniciar la compilación remota. Vercel entrega una URL HTTPS.

## Proxy y rutas

El cliente conserva `/backend` como base. `vercel.json` reenvía ese prefijo a `https://gateway-production-d23749bc.up.railway.app/backend/`, conservando el resto de la ruta. Así el navegador usa el origen del frontend, con sus cookies HttpOnly y CSRF existentes. La segunda regla devuelve `index.html` para las rutas React, permitiendo abrir o recargar una pantalla directamente. No se habilita caché de respuestas de negocio.

El proxy de `vite.config.js` sigue destinado al desarrollo/preview local. Si cambia el dominio del Gateway, actualizar el destino en `vercel.json` y volver a desplegar.

## Después de obtener la URL

En Railway → Gateway → Variables, actualizar `CORS_ALLOWED_ORIGINS` con el origen exacto del frontend, sin barra final. Para conservar desarrollo local:

```dotenv
CORS_ALLOWED_ORIGINS=http://localhost:5173,http://127.0.0.1:5173,https://TU-FRONTEND.vercel.app
```

Reemplazar el ejemplo por el dominio real y aplicar los cambios en Railway. Conservar `GATEWAY_COOKIE_SECURE=true`; el Gateway requiere HTTPS para las cookies de entrega. Los dominios de preview son diferentes: no se autorizan automáticamente ni mediante comodines.

## Alcance de esta preparación

Solo revisión estática de configuración y archivos publicados; sin instalar dependencias, ejecutar builds, iniciar servicios ni hacer peticiones funcionales. El build remoto, la conexión de Vercel, el login, cookies/CSRF, navegación, archivos y disponibilidad de proveedores siguen pendientes de comprobar. Publicar Git no confirma el funcionamiento del sistema.

El script `revisar:local` del paquete requiere `../../docs/herramientas/revisar_front_parte3.cjs` de la carpeta de trabajo original. No forma parte del build de Vercel ni funciona en un clon aislado de este repositorio sin esa herramienta.
