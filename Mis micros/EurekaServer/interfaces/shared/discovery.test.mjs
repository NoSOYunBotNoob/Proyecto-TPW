import {test} from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import {selectInstance,apiBridge} from './discovery.mjs';
import config from './apis.config.mjs';
test('Eureka selecciona sólo instancias UP, tanto objeto como arreglo',()=>{
 assert.equal(selectInstance({application:{instance:[{status:'DOWN'},{status:'UP',hostName:'local'}]}}).hostName,'local');
 assert.equal(selectInstance({application:{instance:{status:'UP',hostName:'single'}}}).hostName,'single');
 assert.equal(selectInstance({application:{instance:{status:'DOWN'}}}),undefined);
 assert.equal(selectInstance({}),undefined);
});
test('proxy conserva autenticación y multipart, no propaga secretos internos ni permite otros destinos',async()=>{
 const backend=http.createServer(async(req,res)=>{let body='';for await(const chunk of req)body+=chunk;res.setHeader('Content-Type','application/json');res.end(JSON.stringify({url:req.url,auth:req.headers.authorization,internal:req.headers['x-coordinacion'],type:req.headers['content-type'],body}));});
 await new Promise(resolve=>backend.listen(0,'127.0.0.1',resolve));
 const old=config.discovery, fallback=config.services.qr.fallback, eventFallback=config.services.eventos.fallback;
 config.discovery=false;config.services.qr.fallback=`http://127.0.0.1:${backend.address().port}`;
 config.services.eventos.fallback=config.services.qr.fallback;
 let middleware;apiBridge().configureServer({middlewares:{use(fn){middleware=fn}}});
 const bridge=http.createServer((req,res)=>middleware(req,res,()=>{res.statusCode=404;res.end()}));
 await new Promise(resolve=>bridge.listen(0,'127.0.0.1',resolve));
 try{
 const base=`http://127.0.0.1:${bridge.address().port}`;
 const form=new FormData();form.append('estudianteId','12');form.append('imagen',new Blob(['png']),'qr.png');
 const response=await fetch(base+'/backend/qr/api/qr/escanear',{method:'POST',headers:{Authorization:'Bearer test','X-Coordinacion':'private'},body:form});
 const data=await response.json();assert.equal(data.auth,'Bearer test');assert.equal(data.internal,undefined);assert.match(data.type,/multipart/);assert.match(data.body,/qr.png/);
 assert.equal((await fetch(base+'/backend/qr/interno/agenda')).status,404);
 assert.equal((await fetch(base+'/backend/unknown/api/qr')).status,404);
 const event=await fetch(base+'/backend/eventos/api/evento/9',{headers:{Authorization:'Bearer test'}});
 assert.equal((await event.json()).auth,'Bearer test');
 const catalog=await fetch(base+'/backend/eventos/api/evento',{headers:{Authorization:'Bearer test'}});
 const catalogBody=await catalog.json();assert.equal(catalogBody.url,'/api/evento');assert.equal(catalogBody.auth,'Bearer test');
 assert.equal((await fetch(base+'/backend/eventos/api/evento',{method:'POST'})).status,404);
 assert.equal((await fetch(base+'/backend/eventos/api/evento/9',{method:'DELETE'})).status,404);
 assert.equal((await fetch(base+'/backend/usuarios/api/usuarios/internal/12')).status,404);
 assert.equal((await fetch(base+'/backend/usuarios/api/usuarios')).status,404);
 }finally{config.discovery=old;config.services.qr.fallback=fallback;config.services.eventos.fallback=eventFallback;await Promise.all([new Promise(r=>bridge.close(r)),new Promise(r=>backend.close(r))]);}
});
