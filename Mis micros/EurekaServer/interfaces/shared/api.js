export async function request(service, path, { method = 'GET', body, token, binary = false } = {}) {
  const multipart = body instanceof FormData;
  const response = await fetch(`/backend/${service}${path}`, {
    method, headers: { ...(token ? { Authorization: `Bearer ${token}` } : {}), ...(!multipart && body ? { 'Content-Type': 'application/json' } : {}) },
    body: body ? (multipart ? body : JSON.stringify(body)) : undefined,
    signal: AbortSignal.timeout(35000),
  });
  if (!response.ok) {
    const raw = await response.text();
    let detail;
    try {
      const data = JSON.parse(raw);
      detail = [data.message, data.detail, data.mensaje].find(value => typeof value === 'string');
      if (!detail && data.errors) {
        detail = Object.values(data.errors).flat().filter(value => typeof value === 'string').join(' · ');
      }
    } catch { detail = raw.startsWith('<') ? '' : raw; }
    throw new Error(`${response.status}: ${response.status === 401 ? 'La sesión venció o el token no es válido.' : response.status === 403 ? 'Tu cuenta no tiene permisos para esta operación.' : detail || (response.status>=500?'El servidor no pudo completar la consulta. Comprueba sus registros, Autenticación y los servicios relacionados.':'No se pudo completar la operación.')}`);
  }
  if (response.status === 204 || response.headers.get('content-length') === '0') return null;
  if (binary) return response.blob();
  const text = await response.text(); return text ? JSON.parse(text) : null;
}
