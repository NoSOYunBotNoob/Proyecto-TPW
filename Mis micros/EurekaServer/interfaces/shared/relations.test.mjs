import {test} from 'node:test';
import assert from 'node:assert/strict';
import {createServer} from 'vite';
test('formularios usan catálogos reales, limpian dependencias y dejan estado y espacio al backend',async()=>{
 const vite=await createServer({configFile:false,optimizeDeps:{noDiscovery:true,entries:[]},server:{middlewareMode:true,watch:null,hmr:false},appType:'custom'});
 try{
  const {collection,recordId,recordLabel,resetRelations}=await vite.ssrLoadModule('/shared/RelationFields.jsx');
  const {schemas}=await vite.ssrLoadModule('/shared/schemas.js');
  const student={numeroControl:'A123',usuario:{usuarioId:14,nombre:'Ana',apellidos:'López'}};
  assert.equal(recordId(student,'estudianteId'),14);assert.equal(recordLabel(student,'estudianteId'),'Ana López · A123');
  assert.deepEqual(collection({content:[student]}),[student]);assert.throws(()=>collection({error:'fallo'}));
  assert.deepEqual(resetRelations({eventoId:1,agendaId:2,fechaEvento:'2026-12-01',estudianteId:14},3),{eventoId:3,agendaId:'',fechaEvento:'',estudianteId:14,sesionId:''});
  assert.equal(schemas.inscripciones.fields.some(f=>f.name==='estado'),false);
  assert.equal(schemas.agenda.fields.some(f=>f.name==='espacioId'),false);
 }finally{await vite.close()}
});
