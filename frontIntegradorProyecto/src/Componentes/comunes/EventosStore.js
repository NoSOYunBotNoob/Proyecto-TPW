import { createContext, useContext } from 'react';
export const EventosContext = createContext(null);
export const useEventos = () => useContext(EventosContext);
export function actualizarCatalogos() {
  window.dispatchEvent(new Event('eventoitch:catalogos'));
}
