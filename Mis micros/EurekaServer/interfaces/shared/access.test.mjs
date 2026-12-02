import test from 'node:test';
import assert from 'node:assert/strict';
import {accessFromToken} from './access.mjs';
const token=(roles,extra={})=>'test.'+Buffer.from(JSON.stringify({roles,usuarioId:7,exp:Math.floor(Date.now()/1000)+3600,...extra})).toString('base64url')+'.test';
test('el estudiante solo opera con su propia identidad',()=>{
 const a=accessFromToken(token(['ROLE_ESTUDIANTE']));assert.equal(a.staff,false);assert.equal(a.ownStudentId,'7');assert.equal(a.canEnroll,true);assert.equal(a.canScan,true);
});
test('docente y administrador mantienen gestion y seleccion de estudiantes',()=>{
 for(const role of ['ROLE_DOCENTE','ROLE_ADMIN','ROLE_ORGANIZADOR']){const a=accessFromToken(token([role]));assert.equal(a.staff,true);assert.equal(a.ownStudentId,'');}
});
test('tokens invalidos, vencidos, de servicio o sin rol no habilitan acciones',()=>{
 for(const value of ['', 'no-jwt',token(['ROLE_ADMIN'],{exp:1}),token(['SERVICE_QR','ROLE_ADMIN']),token(['ROLE_ADMIN'],{tipo:'service'}),token(['ROLE_ADMIN'],{usuarioId:null}),token(['ROLE_USUARIO'])]){
  const a=accessFromToken(value);assert.equal(a.staff,false);assert.equal(a.canEnroll,false);assert.equal(a.canScan,false);
 }
});
