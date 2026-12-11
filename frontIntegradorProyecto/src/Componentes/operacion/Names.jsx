import { useContext, useEffect, useMemo, useState } from 'react';
import { request } from './api';
import { useEventos } from '../comunes/EventosStore';
import { createNameResolver } from './resolverNombres.mjs';
import { NamesContext, CatalogKey, AgendaScheduleContext } from './namesContext';
export function NamesProvider({
  sessionKey,
  children
}) {
  const {
    eventos
  } = useEventos();
  const [revision, setRevision] = useState(0);
  useEffect(() => {
    const limpiar = () => setRevision(n => n + 1);
    window.addEventListener('eventoitch:limpiar-datos', limpiar);
    return () => window.removeEventListener('eventoitch:limpiar-datos', limpiar);
  }, []);
  const resolve = useMemo(() => sessionKey ? createNameResolver((service, path) => {
    const id = service === 'eventos' ? path.match(/^\/api\/evento\/(\d+)$/)?.[1] : null;
    const known = id && eventos.find(e => String(e.id) === id);
    return known ? Promise.resolve(known) : request(service, path, {
      sessionKey
    });
  }, revision) : null, [sessionKey, eventos, revision]);
  const schedules = useMemo(() => {
    if (!sessionKey || !resolve) return null;
    const cache = new Map();
    return id => {
      const key = String(id);
      if (cache.size >= 100 && !cache.has(key)) cache.delete(cache.keys().next().value);
      if (!cache.has(key)) cache.set(key, request('agenda', `/api/agenda/${encodeURIComponent(key)}`, {
        sessionKey
      }).then(agenda => ({
        agenda
      })).catch(error => {
        cache.delete(key);
        return ({
        error: error.message
      }); }));
      return cache.get(key);
    };
  }, [sessionKey, resolve]);
  return <CatalogKey.Provider value={sessionKey}><AgendaScheduleContext.Provider value={schedules}><NamesContext.Provider value={resolve}>{children}</NamesContext.Provider></AgendaScheduleContext.Provider></CatalogKey.Provider>;
}
export function EntityName({
  type,
  id
}) {
  const resolve = useContext(NamesContext);
  const [entry, setEntry] = useState(null);
  useEffect(() => {
    let active = true;
    if (resolve && id != null) resolve(type, id).then(result => {
      if (active) setEntry({
        resolve,
        type,
        id,
        ...result
      });
    });
    return () => {
      active = false;
    };
  }, [resolve, type, id]);
  if (id == null) return <span className="text-body-secondary">Sin asignar</span>;
  const current = entry?.resolve === resolve && entry.type === type && entry.id === id ? entry : null;
  return <span title={current?.reason} className={current?.status === 'ready' ? undefined : 'text-body-secondary'}>{current?.label || (resolve ? 'Cargando nombre…' : 'Nombre no disponible')}</span>;
}
