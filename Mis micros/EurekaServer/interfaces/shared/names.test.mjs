import {test} from 'node:test';
import assert from 'node:assert/strict';
import {createNameResolver,extractName} from './names.mjs';

test('resuelve título de evento y nombre completo desde los contratos reales',()=>{
 assert.equal(extractName('eventoId',{id:9,titulo:'Feria de ciencias'},9),'Feria de ciencias');
 assert.equal(extractName('espacioId',{id:4,nombre:'Auditorio'},4),'Auditorio');
 assert.equal(extractName('estudianteId',{usuario:{usuarioId:12,nombre:'Ana',apellidos:'López Pérez'}},12),'Ana López Pérez');
 assert.equal(extractName('estudianteId',{usuario:{usuarioId:13,nombre:'Otra persona'}},12),'');
});
test('reutiliza las consultas repetidas y aísla la caché por cuenta',async()=>{
 let calls=0;
 const resolve=createNameResolver(async(service,path)=>{calls++;assert.equal(service,'eventos');assert.equal(path,'/api/evento/9');return {titulo:'Feria de ciencias'}});
 const [a,b]=await Promise.all([resolve('eventoId',9),resolve('eventoId',9)]);
 assert.equal(calls,1);assert.equal(a.label,'Feria de ciencias');assert.deepEqual(a,b);
 const other=createNameResolver(async()=>({titulo:'Otro evento'}));
 assert.equal((await other('eventoId',9)).label,'Otro evento');
});
test('usa el perfil propio sin asignarlo a otro estudiante y respeta las denegaciones',async()=>{
 const paths=[];
 const resolve=createNameResolver(async(service,path)=>{
  paths.push(path);if(path!=='/api/estudiantes/me')throw Error('403: Sin permiso');
  return {usuario:{usuarioId:12,nombre:'Ana',apellidos:'López'}};
 });
 assert.equal((await resolve('estudianteId',12)).label,'Ana López');
 assert.equal((await resolve('estudianteId',99)).label,'Nombre no disponible');
 assert.equal(paths.filter(p=>p==='/api/estudiantes/me').length,1);
 assert.ok(paths.every(p=>!p.includes('internal')));
 const denied=createNameResolver(async()=>{throw Error('403: Sin permiso')});
 assert.equal((await denied('eventoId',9)).status,'error');
});
