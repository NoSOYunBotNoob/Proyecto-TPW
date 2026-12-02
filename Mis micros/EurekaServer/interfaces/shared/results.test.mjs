import {test} from 'node:test';
import assert from 'node:assert/strict';
import {createServer} from 'vite';
import React from 'react';
import {renderToStaticMarkup} from 'react-dom/server';

test('el ejemplo de sesión se muestra en tabla con etiquetas y formatos, sin DTO ni revisión interna',async()=>{
 const vite=await createServer({configFile:false,optimizeDeps:{noDiscovery:true,entries:[]},server:{middlewareMode:true,watch:null},appType:'custom'});
 try{
  const {default:Result}=await vite.ssrLoadModule('/shared/Results.jsx');
  const session={id:104,agendaId:20,eventoId:9,espacioId:9,fechaOriginal:'2026-11-22',fecha:'2026-11-22',horaInicio:'14:00:00',horaFin:'15:00:00',estadoDisponibilidad:'RESERVADO',modificada:false,revision:0};
  const html=renderToStaticMarkup(React.createElement(Result,{data:[session]}));
  assert.match(html,/<table/);assert.match(html,/<th scope="col">Agenda<\/th>/);
  assert.match(html,/14:00/);assert.match(html,/15:00/);assert.match(html,/Reservado/);assert.match(html,/Sin cambios/);
  assert.doesNotMatch(html,/<pre|agendaId|estadoDisponibilidad|revision|14:00:00|"id"/);
  const detail=renderToStaticMarkup(React.createElement(Result,{data:{id:20,publicada:true,sesiones:[session]}}));
  assert.match(detail,/<dl/);assert.match(detail,/Publicada/);assert.match(detail,/<table/);
  const {AgendaCard,SessionCard}=await vite.ssrLoadModule('/shared/AgendaCards.jsx');
  const card=renderToStaticMarkup(React.createElement(AgendaCard,{agenda:{id:20,eventoId:9,espacioId:9,fechaInicio:'2026-11-22',fechaFin:'2026-11-23',horaInicio:'14:00:00',horaFin:'15:00:00',estadoDisponibilidad:'RESERVADO',sesiones:[session]},onSessions(){},onDetail(){},onEdit(){},onDelete(){}}));
  assert.match(card,/<article/);assert.match(card,/Ver sesiones/);assert.doesNotMatch(card,/<table|Evento #9|Espacio #9/);
  const {AccessProvider}=await vite.ssrLoadModule('/shared/Access.jsx');
  const token='test.'+Buffer.from(JSON.stringify({usuarioId:1,roles:['ROLE_ADMIN'],exp:4102444800})).toString('base64url')+'.test';
  const sessionCard=renderToStaticMarkup(React.createElement(AccessProvider,{token},React.createElement(SessionCard,{session,onEdit(){},onCancel(){}})));
  assert.match(sessionCard,/Modificar sesión/);assert.match(sessionCard,/Cancelar sesión/);assert.doesNotMatch(sessionCard,/<table|<pre/);
  const readOnlyCard=renderToStaticMarkup(React.createElement(SessionCard,{session}));
  assert.doesNotMatch(readOnlyCard,/Modificar sesión|Cancelar sesión/);
 }finally{await vite.close()}
});
