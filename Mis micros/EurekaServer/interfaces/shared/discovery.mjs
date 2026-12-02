import config from './apis.config.mjs';
const cache = new Map();
export function selectInstance(body) {
  const instances = body?.application?.instance;
  return (Array.isArray(instances) ? instances : instances ? [instances] : [])
    .find(instance => instance.status === 'UP');
}
export async function resolveService(key) {
  const service = config.services[key];
  if (!service) throw new Error('Servicio desconocido');
  if (!config.discovery) return service.fallback;
  if (cache.get(key)?.until > Date.now()) return cache.get(key).url;
  try {
    const response = await fetch(`${config.eureka.replace(/\/$/, '')}/apps/${encodeURIComponent(service.name.toUpperCase())}`, {
      headers: { Accept: 'application/json' }, signal: AbortSignal.timeout(2500),
    });
    if (!response.ok) throw new Error('Registro no disponible');
    const instance = selectInstance(await response.json());
    if (!instance) throw new Error('Sin instancias UP');
    const secure = String(instance.securePort?.['@enabled']) === 'true';
    const port = (secure ? instance.securePort : instance.port)?.$;
    if (!instance.hostName || !port) throw new Error('Registro incompleto');
    const url = `${secure ? 'https' : 'http'}://${instance.hostName}:${port}`;
    cache.set(key, { url, until: Date.now() + 15000 });
    return url;
  } catch { return service.fallback; }
}
export function apiBridge() {
  function configure(server) {
    server.middlewares.use(async (req, res, next) => {
      const match = req.url?.match(/^\/backend\/(agenda|inscripciones|qr|eventos|espacios|usuarios)(\/api\/[^?]*)(\?.*)?$/);
      if (!match) return next();
      const catalogs = {
        eventos: /^\/api\/evento(?:\/[1-9][0-9]*)?$/,
        espacios: /^\/api\/espacio(?:\/[1-9][0-9]*)?$/,
        usuarios: /^\/api\/estudiantes(?:\/(?:[1-9][0-9]*|me))?$/,
      };
      if (catalogs[match[1]] && (req.method !== 'GET' || !catalogs[match[1]].test(match[2]))) {
        res.statusCode = 404;
        return res.end();
      }
      // Sólo rutas públicas API, sin redirecciones ni cabeceras internas.
      try {
        const target = await resolveService(match[1]);
        const headers = {};
        for (const key of ['authorization', 'content-type', 'accept', 'idempotency-key']) {
          if (req.headers[key]) headers[key] = req.headers[key];
        }
        const response = await fetch(target + match[2] + (match[3] || ''), {
          method: req.method, headers, redirect: 'manual',
          ...(!['GET', 'HEAD'].includes(req.method) ? { body: req, duplex: 'half' } : {}),
          signal: AbortSignal.timeout(30000),
        });
        res.statusCode = response.status;
        for (const key of ['content-type', 'content-disposition', 'location']) {
          if (response.headers.has(key)) res.setHeader(key, response.headers.get(key));
        }
        res.setHeader('Cache-Control', 'no-store');
        res.end(Buffer.from(await response.arrayBuffer()));
      } catch {
        res.statusCode = 502;
        res.setHeader('Content-Type', 'application/json');
        res.end(JSON.stringify({ message: 'No se pudo conectar al microservicio. Comprueba que esté iniciado y registrado en Eureka.' }));
      }
    });
  }
  return { name: 'eventoitch-discovery', configureServer: configure, configurePreviewServer: configure };
}
