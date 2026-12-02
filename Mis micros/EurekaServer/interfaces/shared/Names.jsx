import React,{createContext,useContext,useEffect,useMemo,useState} from 'react';
import {request} from './api';
import {createNameResolver} from './names.mjs';
const NamesContext=createContext(null);
const CatalogToken=createContext('');
const AgendaScheduleContext=createContext(null);
export const useAgendaSchedule=()=>useContext(AgendaScheduleContext);
export const useCatalogToken=()=>useContext(CatalogToken);
export function NamesProvider({token,children}){
 const resolve=useMemo(()=>token?createNameResolver((service,path)=>request(service,path,{token})):null,[token]);
 const schedules=useMemo(()=>{
  if(!token)return null;
  const cache=new Map();
  return id=>{
   const key=String(id);
   if(!cache.has(key))cache.set(key,request('agenda',`/api/agenda/${encodeURIComponent(key)}`,{token}).then(agenda=>({agenda})).catch(error=>({error:error.message})));
   return cache.get(key);
  };
 },[token]);
 return <CatalogToken.Provider value={token}><AgendaScheduleContext.Provider value={schedules}><NamesContext.Provider value={resolve}>{children}</NamesContext.Provider></AgendaScheduleContext.Provider></CatalogToken.Provider>;
}
export function EntityName({type,id}){
 const resolve=useContext(NamesContext);
 const [entry,setEntry]=useState(null);
 useEffect(()=>{
  let active=true;setEntry(null);
  if(resolve&&id!=null)resolve(type,id).then(result=>{if(active)setEntry({resolve,type,id,...result})});
  return()=>{active=false};
 },[resolve,type,id]);
 if(id==null)return <span className="text-body-secondary">Sin asignar</span>;
 const current=entry?.resolve===resolve&&entry.type===type&&entry.id===id?entry:null;
 return <span title={current?.reason} className={current?.status==='ready'?undefined:'text-body-secondary'}>{current?.label||(resolve?'Cargando nombre…':'Nombre no disponible')}</span>;
}
