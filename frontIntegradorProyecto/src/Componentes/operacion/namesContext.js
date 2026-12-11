import { createContext, useContext } from 'react';
export const NamesContext = createContext(null);
export const CatalogKey = createContext('');
export const AgendaScheduleContext = createContext(null);
export const useAgendaSchedule = () => useContext(AgendaScheduleContext);
export const useCatalogKey = () => useContext(CatalogKey);
