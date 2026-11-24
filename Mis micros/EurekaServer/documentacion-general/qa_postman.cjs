const fs=require('node:fs');
const vm=require('node:vm');
const assert=require('node:assert/strict');
const path=require('node:path');
const base=__dirname,out='C:/Consultas Postman';
const c=JSON.parse(fs.readFileSync(path.join(out,'EventoITCH_general.postman_collection.json'),'utf8'));
const env=JSON.parse(fs.readFileSync(path.join(out,'EventoITCH_local.postman_environment.json'),'utf8'));
const inv=JSON.parse(fs.readFileSync(path.join(base,'inventario.json'),'utf8'));
const flat=items=>items.flatMap(x=>x.item?flat(x.item):[x]);
const requests=flat(c.item),vars=new Map(env.values.map(x=>[x.key,x.value]));
assert.equal(c.info.schema,'https://schema.getpostman.com/json/collection/v2.1.0/collection.json');
assert.equal(c.item.length,13);assert.equal(requests.length,209);
assert.equal(new Set(env.values.map(x=>x.key)).size,env.values.length);
for(const v of env.values)if(v.type==='secret')assert.equal(v.value,'','Un secreto no esta vacio: '+v.key);
const refs=[...JSON.stringify(c).matchAll(/\{\{([^{}]+)\}\}/g)].map(x=>x[1]);
for(const k of refs)assert(vars.has(k),'Variable no definida '+k);
const actual=[];
for(let i=0;i<inv.length;i++){
 const s=inv[i];
 const folder=c.item.find(x=>flat(x.item).some(y=>y.request.description&&y.request.description.includes(s.endpoints[0].file)));
 // Se verifica por la URL de servicio, no por nombres de carpeta traducidos.
 const found=requests.filter(x=>x.request.description&&x.request.description.includes('Fuente: ')&&
  x.request.url.raw.startsWith('{{'+s.id+'_url}}'));
 assert.equal(found.length,s.endpoints.length,s.id);
 for(const e of s.endpoints){
  const r=found.find(x=>x.name.startsWith(e.method+' '+e.path+' — '));
  assert(r,'Endpoint faltante '+s.id+' '+e.method+' '+e.path);
  actual.push(s.id+' '+e.method+' '+e.path);
 }
}
assert.equal(new Set(actual).size,165);
function substitute(raw){
 const dummy=k=>vars.get(k)||(/fecha|^inscripcion_(inicio|fin)$|entrada_manual/.test(k)?'2026-11-20T10:00:00':/hora/.test(k)?'10:00:00':/(_id|revision)$/.test(k)?'1':'prueba');
 return raw.replace(/\{\{([^{}]+)\}\}/g,(_,k)=>String(dummy(k)));
}
let rawBodies=0,scripts=0;
for(const r of requests){
 assert(['GET','POST','PUT','DELETE','PATCH'].includes(r.request.method));
 if(r.request.body?.mode==='raw'){JSON.parse(substitute(r.request.body.raw));rawBodies++;}
 if(r.request.body?.mode==='formdata')assert(!r.request.header.some(h=>h.key.toLowerCase()==='content-type'),'Boundary manual incorrecto');
 for(const ev of r.event||[]){new vm.Script(ev.script.exec.join('\n'));scripts++;}
}
for(const ev of c.event||[]){new vm.Script(ev.script.exec.join('\n'));scripts++;}
function context(response,url='{{agenda_url}}/api/agenda'){
 const values=new Map(env.values.map(x=>[x.key,x.value])),headers={};
 const pm={environment:{get:k=>values.get(k),set:(k,v)=>values.set(k,String(v)),unset:k=>values.delete(k)},
  request:{url:{toString:()=>url},headers:{upsert:({key,value})=>{headers[key]=value}}},
  response:{code:200,json:()=>response},
  test:(name,fn)=>fn(),expect:v=>({to:{be:{a:t=>assert.equal(typeof v,t),an:t=>assert(t==='array'&&Array.isArray(v))},eql:x=>assert.deepEqual(v,x)}})};
 return {ctx:{pm,Intl,Date,btoa,unescape,encodeURIComponent},values,headers};
}
let t=context({});
vm.runInNewContext(c.event[0].script.exec.join('\n'),{...t.ctx});
assert(/^\d{4}-\d{2}-\d{2}$/.test(t.values.get('fecha_inicio')));
const fecha=t.values.get('fecha_inicio');
vm.runInNewContext(c.event[0].script.exec.join('\n'),{...t.ctx});
assert.equal(t.values.get('fecha_inicio'),fecha);
t=context({},'{{eureka_url}}/eureka/apps');t.values.set('eureka_user','registro');t.values.set('eureka_password','clave-de-prueba');
vm.runInNewContext(c.event[0].script.exec.join('\n'),t.ctx);
assert.equal(t.headers.Authorization,'Basic '+Buffer.from('registro:clave-de-prueba').toString('base64'));
const find=(m,p)=>requests.find(x=>x.name.startsWith(m+' '+p+' — '));
const run=(r,t)=>{for(const e of r.event||[])vm.runInNewContext(e.script.exec.join('\n'),t.ctx);};
t=context({id:91,sesiones:[{id:731,fechaOriginal:'2026-11-20',fecha:'2026-11-20',revision:0}]});
run(find('POST','/api/agenda'),t);
assert.equal(t.values.get('agenda_id'),'91');assert.equal(t.values.get('sesion_id'),'731');assert.equal(t.values.get('sesion_revision'),'0');
t=context([{id:91,sesiones:[{id:731}]}]);t.values.set('sesion_id','555');
run(find('GET','/api/agenda'),t);assert.equal(t.values.get('sesion_id'),'555','Un listado de agendas no debe reemplazar el ID de sesion');
t=context({usuario:{usuarioId:42}});
run(find('POST','/api/estudiantes'),t);assert.equal(t.values.get('estudiante_id'),'42');assert.equal(t.values.get('usuario_id'),'42');
t=context({token:'jwt-de-prueba',usuarioId:42,roles:['ROLE_USUARIO','ROLE_ESTUDIANTE']});
run(find('POST','/api/autenticaciones/login'),t);assert.equal(t.values.get('token'),'jwt-de-prueba');assert.equal(t.values.get('usuario_actor'),'42');
assert.equal(find('GET','/api/notificaciones/usuario/{usuarioId}').request.url.raw,'{{notificaciones_url}}/api/notificaciones/usuario/{{usuario_actor}}');
t=context({});t.ctx.pm.response.code=401;t.values.set('token','token-anterior');
run(find('POST','/api/autenticaciones/login'),t);assert(!t.values.has('token'));
const report={carpetas:c.item.length,peticiones:requests.length,rutas_controller:actual.length,variables:vars.size,cuerpos_json_validados:rawBodies,scripts_compilados:scripts,
 pruebas_script:['Fechas iniciales sin sobreescritura','Basic opcional solo para Eureka','IDs de agenda y sesion distintos','Lista de agendas conserva sesion seleccionada','ID anidado de estudiante','Login guarda identidad y roles','Buzon usa actor JWT','Login fallido limpia JWT anterior'],secretos_reales_incluidos:false};
fs.writeFileSync(path.join(base,'qa-postman.json'),JSON.stringify(report,null,2));
console.log(JSON.stringify(report,null,2));
