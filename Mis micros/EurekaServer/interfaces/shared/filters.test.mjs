import {test} from 'node:test';
import assert from 'node:assert/strict';
import {sameFilters,filterConditions,withoutFilters,datePreset} from './filters.mjs';

test('detecta cambios sin aplicar sin confundir espacios, folios y opciones vacías',()=>{
 assert.equal(sameFilters({eventoId:'9',estado:'',nombreEvento:' Feria '},{eventoId:9,nombreEvento:'Feria'}),true);
 assert.equal(sameFilters({publicada:'false'},{publicada:'true'}),false);
 assert.equal(sameFilters({estado:'INSCRITO'},{}),false);
});
test('los intervalos son una condición y se eliminan completos conservando otros borradores',()=>{
 const values={fechaInicio:'2026-11-26',fechaFin:'2026-11-30',horaInicio:'10:00',horaFin:'11:00',publicada:'false'};
 const conditions=filterConditions(values);
 assert.equal(conditions.length,3);
 const hours=conditions.find(c=>c.key==='hours');
 assert.equal(hours.value,'10:00 – 11:00');
 assert.deepEqual(withoutFilters({...values,nombreEvento:'Otra búsqueda'},hours.keys),{fechaInicio:'2026-11-26',fechaFin:'2026-11-30',publicada:'false',nombreEvento:'Otra búsqueda'});
 assert.equal(conditions.find(c=>c.key==='publicada').value,'No');
 assert.match(filterConditions({fechaFin:'2026-11-30'})[0].value,/^Hasta/);
 assert.equal(filterConditions({estado:'EN_LISTA_ESPERA'})[0].value,'En lista de espera');
});
test('los accesos rápidos usan fechas locales y siete días inclusivos incluso al cambiar de año',()=>{
 const now=new Date(2026,11,31,23,59);
 assert.deepEqual(datePreset(0,now),{fecha:'2026-12-31'});
 assert.deepEqual(datePreset(6,now),{fechaInicio:'2026-12-31',fechaFin:'2027-01-06'});
});
