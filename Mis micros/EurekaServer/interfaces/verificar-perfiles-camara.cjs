const {chromium}=require('C:/Program Files/WindowsApps/OpenAI.CodexPrimaryRuntime.v26-1130-1169-0_26.1130.1169.0_x64__3k8sg7r9htsxt/dependencies/node/node_modules/playwright');
const fs=require('node:fs/promises'),path=require('node:path'),http=require('node:http'),assert=require('node:assert/strict');
(async()=>{
 const server=http.createServer((q,r)=>r.end(''));await new Promise(r=>server.listen(0,'127.0.0.1',r));
 const origin='http://127.0.0.1:'+server.address().port;
 const browser=await chromium.launch({executablePath:'C:/Program Files/BraveSoftware/Brave-Browser/Application/brave.exe',headless:true});
 try{
  for(const role of ['ROLE_ESTUDIANTE','ROLE_DOCENTE','ROLE_ADMIN'])for(const app of ['agenda','inscripciones','qr']){
   const context=await browser.newContext({viewport:{width:1280,height:1000}}),calls=[];
   await context.addInitScript(role=>{
    sessionStorage.setItem('eventoitch-token','test.'+btoa(JSON.stringify({usuarioId:14,roles:[role],exp:4102444800}))+'.test');
    window.cameraStops=0;
    navigator.mediaDevices.getUserMedia=async()=>{
     const canvas=document.createElement('canvas');canvas.width=640;canvas.height=480;
     canvas.getContext('2d').fillRect(0,0,640,480);const stream=canvas.captureStream(5);
     for(const track of stream.getTracks()){const stop=track.stop.bind(track);track.stop=()=>{window.cameraStops++;stop()}}
     return stream;
    };
   },role);
   const page=await context.newPage();
   await page.route('**/*',async route=>{
    const request=route.request(),u=new URL(request.url());if(u.origin!==origin)return route.abort();
    if(u.pathname.startsWith('/backend/')){
     calls.push({path:u.pathname,method:request.method(),body:request.postData()});let body=[];
     if(u.pathname==='/backend/eventos/api/evento')body=[{id:8,titulo:'Taller de prueba'}];
     if(u.pathname==='/backend/usuarios/api/estudiantes/me')body={usuario:{usuarioId:14,nombre:'Ana',apellidos:'Prueba'},numeroControl:'A123'};
     if(u.pathname==='/backend/usuarios/api/estudiantes')body=[{usuario:{usuarioId:14,nombre:'Ana',apellidos:'Prueba'}}];
     if(u.pathname==='/backend/agenda/api/agenda')body=[{id:20,eventoId:8,fechaInicio:'2026-12-02',fechaFin:'2026-12-02',fechaInicioEfectiva:'2026-12-02',fechaFinEfectiva:'2026-12-02',horaInicio:'10:00',horaFin:'11:00',estadoDisponibilidad:'RESERVADO',sesiones:[]}];
     if(u.pathname==='/backend/inscripciones/api/inscripciones'&&request.method()==='POST')body={id:10,...request.postDataJSON(),estado:'INSCRITO'};
     if(u.pathname==='/backend/qr/api/qr/escanear')body={mensaje:'Asistencia registrada'};
     return route.fulfill({contentType:'application/json',body:JSON.stringify(body)});
    }
    try{const file=path.join(__dirname,app,'dist',u.pathname==='/'?'index.html':u.pathname.slice(1));return route.fulfill({body:await fs.readFile(file),contentType:file.endsWith('.js')?'application/javascript':file.endsWith('.css')?'text/css':'text/html'})}catch{return route.fulfill({status:404,body:''})}
   });
   await page.goto(origin);
   const student=role==='ROLE_ESTUDIANTE';
   assert.equal((await page.getByRole('button',{name:app==='agenda'?'Crear agenda':app==='qr'?'Crear código QR':'Crear inscripción',exact:true}).count())>0,!(student&&app!=='inscripciones'));
   if(app==='agenda'&&student){assert.equal(await page.getByRole('button',{name:'Editar',exact:true}).count(),0);assert.equal(await page.getByRole('button',{name:'Eliminar',exact:true}).count(),0)}
   if(app==='inscripciones'&&student){
    await page.getByRole('button',{name:'Crear inscripción',exact:true}).first().click();const dialog=page.locator('dialog[open]');
    const identity=dialog.getByLabel('Estudiante *',{exact:true});await identity.waitFor();assert.equal(await identity.getAttribute('readonly'),'');
    await dialog.getByLabel('Evento *',{exact:true}).selectOption('8');await dialog.getByRole('radio').check();await dialog.getByRole('button',{name:'Guardar cambios'}).click();
    await page.getByRole('heading',{name:'Detalle de inscripción'}).waitFor();
    const sent=calls.find(c=>c.path==='/backend/inscripciones/api/inscripciones'&&c.method==='POST');assert.equal(JSON.parse(sent.body).estudianteId,14);
    assert.equal(calls.filter(c=>c.path==='/backend/usuarios/api/estudiantes').length,0);
   }
   if(app==='qr'){
    if(!student)await page.getByRole('button',{name:'Asistencia y generación',exact:true}).click();
    if(student){assert.equal(calls.filter(c=>c.path==='/backend/qr/api/qr'&&c.method==='GET').length,0);assert.equal(await page.getByRole('button',{name:/Generar por evento/}).count(),0)}
    else await page.getByLabel('Estudiante *',{exact:true}).selectOption('14');
    await page.getByRole('button',{name:'Abrir cámara',exact:true}).click();
    const capture=page.getByRole('button',{name:'Capturar y registrar asistencia',exact:true});await capture.waitFor();
    await page.waitForFunction(()=>document.querySelector('video')?.videoWidth>0);await capture.click();
    await page.getByText('Asistencia registrada',{exact:true}).waitFor();
    const sent=calls.find(c=>c.path==='/backend/qr/api/qr/escanear');assert(sent);assert.match(sent.body,/name="imagen"/);assert.match(sent.body,/name="estudianteId"\r\n\r\n14/);
    assert(await page.evaluate(()=>window.cameraStops>0));assert.equal(await page.locator('video').count(),0);
    await page.getByRole('button',{name:'Abrir cámara',exact:true}).click();await page.locator('video').waitFor();
    if(student){assert.equal(await page.locator('input[type=file]').count(),0);assert.equal(await page.getByRole('button',{name:/Usar token QR/}).count(),0);await page.getByRole('button',{name:'Cerrar cámara',exact:true}).click();}else await page.getByRole('button',{name:/Usar token QR/}).click();assert.equal(await page.locator('video').count(),0);assert(await page.evaluate(()=>window.cameraStops>=2));
   }
   console.log(role+' / '+app+': permisos, identidad y cámara correctos (datos simulados)');await context.close();
  }
 }finally{await browser.close();server.close()}
})().catch(e=>{console.error(e);process.exit(1)});
