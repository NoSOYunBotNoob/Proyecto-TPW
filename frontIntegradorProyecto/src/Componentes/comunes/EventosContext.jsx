import { useState, useEffect, useCallback, useMemo } from 'react';
import { useLocation } from 'react-router-dom';
import useConsulta from './useConsulta';
import { obtenerIdentidad, tieneRol } from '../../services/SesionService';
import { EventosContext as Context } from './EventosStore';
const VACIO = [];
export function EventosProvider({
  children
}) {
  const identidad = obtenerIdentidad();
  const { pathname } = useLocation();
  const necesitaEventos = /^\/(eventos|agenda|inscripciones|qr|asistencia|constancias|clima|reportes|notificaciones)(\/|$)/.test(pathname);
  const [revision, setRevision] = useState(0);
  const { datos, error, cargando } = useConsulta('eventos', identidad.aprobada && necesitaEventos ? '/api/evento' : null, revision);
  useEffect(() => {
    const actualizar = () => setRevision(n => n + 1);
    window.addEventListener('eventoitch:catalogos', actualizar);
    return () => window.removeEventListener('eventoitch:catalogos', actualizar);
  }, []);
  const eventos = Array.isArray(datos) ? datos : VACIO;
  const usuarioId = identidad.usuarioId;
  const admin = tieneRol('ROLE_ADMINISTRADOR'), organizador = tieneRol('ROLE_ORGANIZADOR');
  const gestiona = useCallback(id => admin || organizador && eventos.some(e => String(e.id) === String(id) && String(e.organizadorId) === String(usuarioId)), [admin, organizador, eventos, usuarioId]);
  const value = useMemo(() => ({
    eventos,
    gestiona,
    datos, error, cargando
  }), [eventos, gestiona, datos, error, cargando]);
  return <Context.Provider value={value}>{children}</Context.Provider>;
}
