import {test} from 'node:test';
import assert from 'node:assert/strict';
import {compareAgenda,sortInscriptionDates,sortQrDates} from './sorting.mjs';
test('ordena agendas en ambas direcciones y mantiene fechas ausentes al final',()=>{
 const rows=[{id:3,fechaInicio:'2026-12-01'},{id:1,fechaInicio:'2026-11-01'},{id:8}];
 assert.deepEqual([...rows].sort(compareAgenda).map(r=>r.id),[3,1,8]);
 assert.deepEqual([...rows].sort((a,b)=>compareAgenda(a,b,'date')).map(r=>r.id),[1,3,8]);
 assert.deepEqual([...rows].sort((a,b)=>compareAgenda(a,b,'date-desc')).map(r=>r.id),[3,1,8]);
 assert.deepEqual([...rows].sort((a,b)=>compareAgenda(a,b,'folio-desc')).map(r=>r.id),[8,3,1]);
 assert.deepEqual([...rows].sort((a,b)=>compareAgenda(a,b,'folio')).map(r=>r.id),[1,3,8]);
});
test('inscripciones se ordenan por fecha antes de dividirlas en páginas sin mutar la respuesta',()=>{
 const rows=[{id:1,fechaInscripcion:'2026-11-30T11:00:00'},{id:2,fechaInscripcion:'2026-11-29T10:00:00'},{id:3,fechaInscripcion:'2026-11-30T11:00:00'},{id:4,fechaInscripcion:null}];
 assert.deepEqual(sortInscriptionDates(rows).map(r=>r.id),[3,1,2,4]);
 assert.deepEqual(sortInscriptionDates(rows,'desc').map(r=>r.id),[3,1,2,4]);
 assert.deepEqual(sortInscriptionDates(rows,'asc').slice(0,2).map(r=>r.id),[2,1]);
 assert.deepEqual(rows.map(r=>r.id),[1,2,3,4]);
});
test('QR se ordena por fecha de sesión, no por generación, en ambos sentidos',()=>{
 const rows=[{id:1,fechaEvento:'2026-12-03',fechaGeneracion:'2026-11-01'},{id:2,fechaEvento:'2026-12-01',fechaGeneracion:'2026-11-30'},{id:3,fechaEvento:'2026-12-03'},{id:4,fechaEvento:null}];
 assert.deepEqual(sortQrDates(rows).map(r=>r.id),[3,1,2,4]);
 assert.deepEqual(sortQrDates(rows,'asc').map(r=>r.id),[2,1,3,4]);
 assert.deepEqual(sortQrDates(rows,'desc').map(r=>r.id),[3,1,2,4]);
 assert.deepEqual(rows.map(r=>r.id),[1,2,3,4]);
});
