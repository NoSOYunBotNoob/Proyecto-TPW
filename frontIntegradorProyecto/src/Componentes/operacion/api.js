import { datos } from '../../services/DominioService';
import { obtenerMensajeError } from '../../services/SesionService';
export async function request(service, path, {
  method = 'GET',
  body,
  binary = false,
  signal
} = {}) {
  try {
    const result = await datos(service, path, {
      method,
      body,
      binary,
      signal
    });
    if (service === 'agenda' && !['GET', 'HEAD'].includes(method.toUpperCase())) window.dispatchEvent(new Event('eventoitch:catalogos'));
    return result;
  } catch (error) {
    const e = new Error(obtenerMensajeError(error));
    e.status = error.response?.status;
    throw e;
  }
}
