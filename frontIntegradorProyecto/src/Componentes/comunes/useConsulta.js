import { useEffect, useState } from 'react';
import { consulta } from '../../services/DominioService';
import { obtenerMensajeError } from '../../services/SesionService';
export default function useConsulta(servicio, ruta, revision = 0) {
  const clave = servicio + '|' + ruta + '|' + revision;
  const [estado, setEstado] = useState({
    clave: '',
    datos: null,
    error: '',
    cargando: Boolean(ruta)
  });
  useEffect(() => {
    if (!ruta) return undefined;
    const controller = new AbortController();
    Promise.resolve().then(() => consulta(servicio, ruta, controller.signal, revision > 0)).then(datos => {
      if (!controller.signal.aborted) setEstado({
        clave,
        datos,
        error: '',
        cargando: false
      });
    }).catch(error => {
      if (!controller.signal.aborted && error.code !== 'ERR_CANCELED') setEstado({
        clave,
        datos: null,
        error: obtenerMensajeError(error),
        cargando: false
      });
    });
    return () => controller.abort();
  }, [servicio, ruta, revision, clave]);
  return estado.clave === clave ? estado : {
    datos: null,
    error: '',
    cargando: Boolean(ruta)
  };
}
