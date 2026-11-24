import json,re,uuid
from pathlib import Path
from contenido import *
from endpoints import R,permiso,url
OUT=Path('C:/Consultas Postman')
OUT.mkdir(exist_ok=True)
NUMERIC={'usuario_id','estudiante_id','docente_id','autenticacion_id','rol_id','categoria_id','tipo_espacio_id','espacio_id','organizador_id','evento_id','agenda_id','sesion_id','sesion_revision','inscripcion_id','qr_id','asistencia_id','constancia_id','consulta_clima_id','evaluacion_id','notificacion_id','tipo_notificacion_id','latitud','longitud'}
def cuerpo(key):
    value=MODELOS[key][1]
    if key=='estudiante':value=dict(value,usuario=dict(PERFIL,email='{{email_estudiante}}'))
    if key=='docente':value=dict(value,usuario=dict(PERFIL,email='{{email_docente}}'))
    raw=json.dumps(value,ensure_ascii=False,indent=2)
    return re.sub(r'"\{\{([^{}]+)\}\}"',lambda m:'{{'+m[1]+'}}' if m[1] in NUMERIC else m[0],raw)

PRE=r"""
// Solo prepara fechas y la autenticación opcional de Eureka. No llama APIs.
function fechaLocal(d) {
  const p = new Intl.DateTimeFormat('en-CA', {timeZone:'America/Mexico_City',
    year:'numeric',month:'2-digit',day:'2-digit'}).formatToParts(d);
  const x = Object.fromEntries(p.map(v => [v.type,v.value]));
  return x.year + '-' + x.month + '-' + x.day;
}
function sumarDia(s,n) { const d=new Date(s+'T12:00:00Z'); d.setUTCDate(d.getUTCDate()+n); return d.toISOString().slice(0,10); }
function inicial(k,v) { if(!pm.environment.get(k)) pm.environment.set(k,String(v)); }
const hoy=fechaLocal(new Date());
inicial('fecha_inicio',sumarDia(hoy,1));
inicial('fecha_fin',sumarDia(hoy,3));
inicial('fecha_original',pm.environment.get('fecha_inicio'));
inicial('fecha_sesion',pm.environment.get('fecha_inicio'));
inicial('fecha_reprogramada',sumarDia(hoy,8));
inicial('inscripcion_inicio',hoy+'T00:00:00');
inicial('inscripcion_fin',sumarDia(hoy,1)+'T23:59:59');
inicial('entrada_manual',pm.environment.get('fecha_sesion')+'T'+pm.environment.get('hora_inicio'));
inicial('clave_evaluacion','postman-evaluacion-'+Date.now());
inicial('clave_aviso','postman-aviso-'+Date.now());
if(pm.request.url.toString().startsWith('{{eureka_url}}') && pm.environment.get('eureka_user')){
  const cred=pm.environment.get('eureka_user')+':'+(pm.environment.get('eureka_password')||'');
  pm.request.headers.upsert({key:'Authorization',value:'Basic '+btoa(unescape(encodeURIComponent(cred)))});
}
""".strip()

def after(e):
    s,m,p=e['service'],e['method'],e['path']
    common="if(pm.response.code>=200 && pm.response.code<300){ let j; try{j=pm.response.json();}catch(e){}; if(j){\n"
    end="\n}}"
    if s=='autenticacion' and p.endswith('/login'):
        return r"""
if(pm.response.code===200){
  const j=pm.response.json();
  pm.test('Login incluye token identidad y roles',function(){
    pm.expect(j.token).to.be.a('string');pm.expect(j.usuarioId).to.be.a('number');pm.expect(j.roles).to.be.an('array');
  });
  pm.environment.set('token',j.token);
  pm.environment.set('usuario_actor',String(j.usuarioId));
  pm.environment.set('roles_actor',JSON.stringify(j.roles));
  if(j.roles.includes('ROLE_ADMIN'))pm.environment.set('token_admin',j.token);
  if(j.roles.includes('ROLE_ESTUDIANTE')){
    pm.environment.set('token_estudiante',j.token);pm.environment.set('estudiante_id',String(j.usuarioId));
  }
  if(j.roles.some(r=>['ROLE_ADMIN','ROLE_ORGANIZADOR','ROLE_DOCENTE'].includes(r)))
    pm.environment.set('organizador_id',String(j.usuarioId));
} else {pm.environment.unset('token');}
""".strip()
    if s=='autenticacion' and p.endswith('/servicios/token'):
        return r"""
if(pm.response.code===200){
 const j=pm.response.json();pm.environment.set('token_servicio',j.access_token);
 pm.environment.set('tipo_cliente_servicio',pm.environment.get('cliente_servicio'));
 pm.test('Token técnico sin reemplazar sesión humana',()=>pm.expect(j.token_type).to.eql('Bearer'));
} else {pm.environment.unset('token_servicio');}
""".strip()
    code=[]
    if m=='POST' and e.get('capture'):
        var=e['capture']
        if s=='usuarios':
            code+=["const perfil=j.usuario||j; if(perfil.usuarioId){pm.environment.set('usuario_id',String(perfil.usuarioId));pm.environment.set("+json.dumps(var)+",String(perfil.usuarioId));}"]
        elif s=='qr' and p=='/api/qr':
            code+=["if(j.codigoQr&&j.codigoQr.id)pm.environment.set('qr_id',String(j.codigoQr.id));if(j.token)pm.environment.set('qr_token',j.token);"]
        elif s=='qr':
            code+=["if(j.asistenciaId)pm.environment.set('asistencia_id',String(j.asistenciaId));if(j.sesionId)pm.environment.set('sesion_id',String(j.sesionId));"]
        else:code+=["if(j.id)pm.environment.set("+json.dumps(var)+",String(j.id));"]
    if s=='qr' and m=='PUT':
        code+=["if(j.codigoQr&&j.codigoQr.id)pm.environment.set('qr_id',String(j.codigoQr.id));if(j.token)pm.environment.set('qr_token',j.token);"]
    if s=='agenda' and p in ['/api/agenda','/api/agenda/{id}','/api/agenda/{id}/sesiones'] and m in ['GET','POST','PUT'] and not (m=='GET' and p=='/api/agenda'):
        code+=["const filas=Array.isArray(j)?j:(j.sesiones||[]);if(filas.length){const x=filas[0];if(x.id)pm.environment.set('sesion_id',String(x.id));if(x.fechaOriginal)pm.environment.set('fecha_original',x.fechaOriginal);if(x.fecha)pm.environment.set('fecha_sesion',x.fecha);if(x.revision!==null&&x.revision!==undefined)pm.environment.set('sesion_revision',String(x.revision));}"]
    if s=='agenda' and m=='PUT' and '/sesiones/' in p:
        code+=["if(j.id)pm.environment.set('sesion_id',String(j.id));if(j.fechaOriginal)pm.environment.set('fecha_original',j.fechaOriginal);if(j.fecha)pm.environment.set('fecha_sesion',j.fecha);if(j.revision!==null&&j.revision!==undefined)pm.environment.set('sesion_revision',String(j.revision));"]
    if s=='notificaciones' and p.endswith('/tipos'):
        code+=["if(Array.isArray(j)&&j.length){const t=j.find(x=>x.nombre==='GENERAL')||j[0];pm.environment.set('tipo_notificacion_id',String(t.id));}"]
    return common+'\n'.join(code)+end if code else ''

def interno(e):
    return '/internal/' in e['path'] or e['path'].endswith('/admin-base') or e['path'].startswith('/interno/') or '/coordinacion/' in e['path']
def build_request(e):
    base=url(e);query=e['params']
    active=[(k,v) for k,v,off in query if not off]
    # Form grant_type is a body, not a URL parameter.
    isservice=e['path'].endswith('/servicios/token')
    if isservice:active=[];query=[]
    raw=base+('?'+'&'.join(k+'='+v for k,v in active) if active else '')
    rel=base.split('}}',1)[1]
    u={'raw':raw,'host':['{{'+e['service']+'_url}}'],'path':rel.strip('/').split('/')}
    if query:u['query']=[{'key':k,'value':v,'disabled':off,'description':'Opcional; activar solo si corresponde.' if off else 'Parámetro de la operación.'} for k,v,off in query]
    description=e['description']+'\n\nPermisos: '+permiso(e)+'.\nRespuesta esperada con precondiciones válidas: HTTP '+e['status']+'.'
    if e['note']:description+='\n\n'+e['note']
    if e['model']:description+='\n\nCuerpo: '+MODELOS[e['model']][0]+'. '+MODELOS[e['model']][2]
    description+='\n\nFuente: '+e['file']+'; método '+e['name']+'.'
    req={'method':e['method'],'header':[{'key':'Accept','value':'application/json'}],'url':u,'description':description}
    if e['model']:
        req['body']={'mode':'raw','raw':cuerpo(e['model']),'options':{'raw':{'language':'json'}}}
        req['header'].append({'key':'Content-Type','value':'application/json'})
    if e['path'].endswith('/login') or e['path']=='/.well-known/jwks.json':req['auth']={'type':'noauth'}
    elif isservice:
        req['auth']={'type':'basic','basic':[{'key':'username','value':'{{cliente_servicio}}','type':'string'},{'key':'password','value':'{{secreto_servicio}}','type':'string'}]}
        req['body']={'mode':'urlencoded','urlencoded':[{'key':'grant_type','value':'client_credentials','type':'text'}]}
        req['header'].append({'key':'Content-Type','value':'application/x-www-form-urlencoded'})
    elif interno(e):
        tok='token_service_auth' if e['path'].endswith('/admin-base') else 'token_servicio'
        req['auth']={'type':'bearer','bearer':[{'key':'token','value':'{{'+tok+'}}','type':'string'}]}
    if e['path'].startswith('/interno/'):req['header'].append({'key':'X-Coordinacion','value':'{{coordinacion_token}}'})
    if e['service']=='qr' and e['path']=='/api/qr/escanear':
        req['body']={'mode':'formdata','formdata':[{'key':'imagen','type':'file','src':[]},{'key':'estudianteId','type':'text','value':'{{estudiante_id}}'}]}
    if e['service']=='espacios' and e['path'].endswith('/foto') and e['method']=='PUT':
        req['body']={'mode':'formdata','formdata':[{'key':'fotoLugar','type':'file','src':[]}]}
    if e['path'].endswith('/pdf'):req['header']=[{'key':'Accept','value':'application/pdf'}]
    if e['path'].endswith('/imagen'):req['header']=[{'key':'Accept','value':'image/png'}]
    if e['service']=='espacios' and e['method']=='GET' and e['path'].endswith('/foto'):req['header']=[{'key':'Accept','value':'image/*'}]
    item={'name':e['method']+' '+e['path']+' — '+e['title'],'request':req,'response':[]}
    script=after(e)
    if script:item['event']=[{'listen':'test','script':{'type':'text/javascript','exec':script.splitlines()}}]
    return item

def diag(name,base,path,accept='application/json'):
    return {'name':'GET '+path+' — '+name,'request':{'method':'GET','auth':{'type':'noauth'},'header':[{'key':'Accept','value':accept}],
     'url':'{{'+base+'_url}}'+path,'description':name+'. Consultar salud no concede permisos sobre datos de negocio.'},'response':[]}
def build():
    items=[]
    eureka=[diag('Panel del registro','eureka','/','text/html'),diag('Instancias registradas','eureka','/eureka/apps'),diag('Una aplicación registrada','eureka','/eureka/apps/{{servicio_eureka}}'),diag('Una instancia registrada','eureka','/eureka/apps/{{servicio_eureka}}/{{instancia_eureka}}'),diag('Salud de Eureka','eureka','/actuator/health'),diag('Información de Eureka','eureka','/actuator/info')]
    items.append({'name':'01 Eureka','description':'Registro y diagnóstico. Sin JWT. Si hay Basic, llenar eureka_user y eureka_password; el script adjunta el encabezado. No registrar instancias a mano para simular disponibilidad.','item':eureka})
    for num,s in enumerate(ORDEN,2):
        es=[R[(s,e['method'],e['path'])] for e in POR_ID[s]['endpoints']]
        groups=[]
        preferred=['Acceso y sesión','Operaciones','Altas y actualizaciones','Bajas y cancelaciones','Integración y entregas','Integración interna']
        for group in preferred:
            subset=[build_request(e) for e in es if e['group']==group]
            if subset:groups.append({'name':group,'item':subset})
        health=[diag('Salud del servicio',s,'/actuator/health'),diag('Sonda de proceso vivo',s,'/actuator/health/liveness'),diag('Sonda de disponibilidad',s,'/actuator/health/readiness')]
        if s=='qr':health.extend([diag('Página de prueba QR',s,'/escanear.html','text/html'),diag('Script de la página de prueba',s,'/escanear.js','text/javascript')])
        groups.append({'name':'Salud y diagnóstico','item':health})
        items.append({'name':f'{num:02} {TITULOS[s]}','description':'El Word explica cambios de código, modelos y reglas. Las rutas internas no son un atajo para React. Todas las peticiones humanas heredan el token del último login, no un token ADMIN oculto.','item':groups})
    collection={'info':{'_postman_id':str(uuid.uuid4()),'name':'EventoITCH Guía general por microservicio','schema':'https://schema.getpostman.com/json/collection/v2.1.0/collection.json',
      'description':'Biblioteca de las 165 rutas de controller verificadas, más salud y diagnóstico. Usar junto con el Word y el entorno local. Ejecución individual: NO es una secuencia para Run de toda la colección. Las bajas y cancelaciones modifican datos. No contiene secretos reales. Los ejemplos de fechas se inicializan solo si están vacíos. No se ejecutó esta colección sobre las bases reales al documentarla.'},
      'auth':{'type':'bearer','bearer':[{'key':'token','value':'{{token}}','type':'string'}]},
      'event':[{'listen':'prerequest','script':{'type':'text/javascript','exec':PRE.splitlines()}}],'item':items}
    defaults={s+'_url':'http://localhost:'+str(p) for s,p in PUERTOS.items()}
    defaults.update({k:'' for k in NUMERIC if k not in ['latitud','longitud']})
    defaults.update({'latitud':'17.55','longitud':'-99.50','hora_inicio':'10:00:00','hora_fin':'11:00:00','username':'','password':'','username_nuevo':'alumno_demo','password_nuevo':'',
      'token':'','token_admin':'','token_estudiante':'','token_servicio':'','token_service_auth':'','usuario_actor':'','roles_actor':'','cliente_servicio':'','secreto_servicio':'','tipo_cliente_servicio':'',
      'qr_token':'','coordinacion_token':'','eureka_user':'','eureka_password':'','servicio_eureka':'EVENTOITCH-USUARIOS','instancia_eureka':'','email_usuario':'persona.demo@example.invalid',
      'email_estudiante':'alumno.demo@example.invalid','email_docente':'docente.demo@example.invalid','email_destinatario':'','numero_control':'26000001','rfc_docente':'XAXX010101000',
      'telefono_usuario':'7470000000','buscar_nombre':'Prueba','buscar_titulo':'Prueba','buscar_tipo':'Aula','estado_inscripcion':'EN_LISTA_ESPERA'})
    for k in ['fecha_inicio','fecha_fin','fecha_original','fecha_sesion','fecha_reprogramada','inscripcion_inicio','inscripcion_fin','entrada_manual','clave_evaluacion','clave_aviso']:defaults[k]=''
    secret=lambda k: k.startswith('token') or k=='qr_token' or 'password' in k or 'secreto' in k or k=='coordinacion_token'
    environment={'id':str(uuid.uuid4()),'name':'EventoITCH local sin credenciales','values':[{'key':k,'value':v,'type':'secret' if secret(k) else 'default','enabled':True} for k,v in defaults.items()],
      '_postman_variable_scope':'environment','_postman_exported_at':'2026-11-19T00:00:00.000Z','_postman_exported_using':'Guía técnica EventoITCH'}
    (OUT/'EventoITCH_general.postman_collection.json').write_text(json.dumps(collection,ensure_ascii=False,indent=2),encoding='utf-8')
    (OUT/'EventoITCH_local.postman_environment.json').write_text(json.dumps(environment,ensure_ascii=False,indent=2),encoding='utf-8')
    return collection,environment
if __name__=='__main__':
    c,e=build()
    def count(items):return sum(count(x['item']) if 'item' in x else 1 for x in items)
    print('Peticiones',count(c['item']),'Variables',len(e['values']))
