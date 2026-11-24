import {test} from 'node:test';
import assert from 'node:assert/strict';
import {format,cleanFilters,validateFilters,matchesSession,sessionRows} from './presentation.mjs';
const session={id:104,agendaId:20,eventoId:9,espacioId:9,fechaOriginal:'2026-11-22',fecha:'2026-11-22',horaInicio:'14:00:00',horaFin:'15:00:00',estadoDisponibilidad:'RESERVADO',modificada:false,revision:0};
test('formatos legibles sin desplazar la fecha ni incluir segundos',()=>{
 assert.match(format('fecha',session.fecha),/22.*nov.*2026/i);
 assert.equal(format('horaInicio',session.horaInicio),'14:00');
 assert.equal(format('estadoDisponibilidad','EN_LISTA_ESPERA'),'En lista de espera');
 assert.equal(format('publicada',false),'Borrador');
 assert.equal(format('eventoId',9),'#9');
});
test('combina fechas, horario y estado sobre la MISMA sesión',()=>{
 assert.equal(matchesSession(session,{fecha:'2026-11-22',hora:'14:30',estadoSesion:'RESERVADO'}),true);
 assert.equal(matchesSession(session,{fecha:'2026-11-23'}),false);
 assert.equal(matchesSession(session,{fechaInicio:'2026-11-21',fechaFin:'2026-11-22',horaInicio:'14:30',horaFin:'16:00'}),true);
 assert.equal(matchesSession(session,{hora:'15:00'}),false);
 assert.equal(matchesSession(session,{horaInicio:'15:00',horaFin:'16:00'}),false);
 assert.equal(matchesSession(session,{estadoSesion:'CANCELADO'}),false);
 const agendas=[{id:20,sesiones:[session,{...session,id:105,fecha:'2026-11-23',estadoDisponibilidad:'CANCELADO'}]}];
 assert.deepEqual(sessionRows(agendas,{fecha:'2026-11-22',estadoSesion:'CANCELADO'}),[]);
 assert.equal(sessionRows(agendas,{fecha:'2026-11-22'})[0].id,104);
});
test('valida intervalos y conserva filtros negativos explícitos',()=>{
 assert.deepEqual(cleanFilters({publicada:'false',inscripcionAbierta:'false',nombreEvento:'  Feria  ',fecha:'',espacioId:null}),{publicada:'false',inscripcionAbierta:'false',nombreEvento:'Feria'});
 assert.ok(validateFilters({horaInicio:'14:00'}));
 assert.ok(validateFilters({horaInicio:'14:00',horaFin:'13:00'}));
 assert.ok(validateFilters({fechaInicio:'2026-11-23',fechaFin:'2026-11-22'}));
 assert.equal(validateFilters({fechaInicio:'2026-11-22',fechaFin:'2026-11-22',horaInicio:'14:00',horaFin:'15:00'}),'');
});
