from pathlib import Path
import json,re
from docx import Document
from docx.shared import Inches,Pt,RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT,WD_CELL_VERTICAL_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from contenido import *
from endpoints import R,permiso,url
from generar_postman import cuerpo,interno

OUT=Path('C:/Consultas Postman')
DEST=OUT/'Guia_general_EventoITCH.docx'
doc=Document()
sec=doc.sections[0]
sec.page_width=Inches(8.5);sec.page_height=Inches(11)
sec.top_margin=sec.bottom_margin=Inches(.7)
sec.left_margin=sec.right_margin=Inches(.75)
sec.footer_distance=Inches(.3)
for name in ['Normal','Title','Subtitle','Heading 1','Heading 2','Heading 3','List Bullet','List Number']:
    st=doc.styles[name];st.font.name='Arial';st.font.color.rgb=RGBColor(0,0,0)
    st.font.size=Pt(10.5)
    st.paragraph_format.line_spacing=1.08
    st.paragraph_format.space_after=Pt(5)
    st.paragraph_format.widow_control=True
for name,size,bold in [('Title',18,True),('Heading 1',14,True),('Heading 2',12,True),('Heading 3',10.5,True)]:
    st=doc.styles[name];st.font.size=Pt(size);st.font.bold=bold
    st.paragraph_format.space_before=Pt(12 if name=='Heading 1' else 9)
    st.paragraph_format.space_after=Pt(5);st.paragraph_format.keep_with_next=True
    rp=st.element.find(qn('w:rPr'))
    if rp is not None:
        for c in rp.findall(qn('w:color')):c.attrib.clear();c.set(qn('w:val'),'000000')
code_style=doc.styles.add_style('Codigo simple',1)
code_style.font.name='Arial';code_style.font.size=Pt(9)
code_style.font.color.rgb=RGBColor(0,0,0)
code_style.paragraph_format.line_spacing=1.0
code_style.paragraph_format.space_before=Pt(1)
code_style.paragraph_format.space_after=Pt(4)
code_style.paragraph_format.left_indent=Inches(.12)
code_style.paragraph_format.widow_control=True
doc.core_properties.title='Guía general de uso e integración de EventoITCH'
doc.core_properties.subject='Microservicios cambios de código contratos y pruebas con Postman'
doc.core_properties.author='Equipo EventoITCH'
doc.core_properties.keywords='EventoITCH microservicios Postman JWT Eureka agenda asistencia constancias'

def p(text='',style=None):
    return doc.add_paragraph(text,style)
def h(text,level=1):return doc.add_heading(text,level)
def bullets(items):
    for x in items:p(x,'List Bullet')
def code(text):
    return p(text,'Codigo simple')
def table(headers,rows,widths):
    t=doc.add_table(rows=1,cols=len(headers));t.alignment=WD_TABLE_ALIGNMENT.CENTER;t.autofit=False
    for i,w in enumerate(widths):t.columns[i].width=Inches(w)
    for i,v in enumerate(headers):t.rows[0].cells[i].text=v
    for row in rows:
        for c,v in zip(t.add_row().cells,row):c.text=str(v)
    for ri,row in enumerate(t.rows):
        for ci,c in enumerate(row.cells):
            c.width=Inches(widths[ci]);c.vertical_alignment=WD_CELL_VERTICAL_ALIGNMENT.CENTER
            tcPr=c._tc.get_or_add_tcPr()
            borders=OxmlElement('w:tcBorders')
            for side in ['top','left','bottom','right']:
                b=OxmlElement('w:'+side);b.set(qn('w:val'),'single');b.set(qn('w:sz'),'4');b.set(qn('w:color'),'D9D9D9');borders.append(b)
            tcPr.append(borders)
            margins=OxmlElement('w:tcMar')
            for side in ['top','left','bottom','right']:
                n=OxmlElement('w:'+side);n.set(qn('w:w'),'85');n.set(qn('w:type'),'dxa');margins.append(n)
            tcPr.append(margins)
            if ri==0:
                sh=OxmlElement('w:shd');sh.set(qn('w:fill'),'EFEFEF');tcPr.append(sh)
            for para in c.paragraphs:
                para.paragraph_format.space_after=Pt(2);para.paragraph_format.line_spacing=1.05
                para.paragraph_format.keep_with_next=False
                for run in para.runs:run.font.name='Arial';run.font.size=Pt(9);run.font.bold=(ri==0)
            if ci==0 and len(headers)<=3:
                for para in c.paragraphs:para.alignment=WD_ALIGN_PARAGRAPH.LEFT
        trPr=row._tr.get_or_add_trPr()
        cant=OxmlElement('w:cantSplit');trPr.append(cant)
    repeat=OxmlElement('w:tblHeader');t.rows[0]._tr.get_or_add_trPr().append(repeat)
    p('')
    return t

footer=sec.footer.paragraphs[0];footer.alignment=WD_ALIGN_PARAGRAPH.CENTER
footer.add_run('Página ')
fld=OxmlElement('w:fldSimple');fld.set(qn('w:instr'),'PAGE');footer._p.append(fld)
for r in footer.runs:r.font.name='Arial';r.font.size=Pt(9)

doc.add_paragraph('Guía general de los microservicios de EventoITCH','Title')
p('Cambios de integración y uso mediante Postman')
p('Versión de trabajo del equipo al 19 de noviembre de 2026')
p('Esta guía está dirigida a los responsables de cada microservicio y a quienes prepararán la aplicación React. Explica primero los cambios de código de cada servicio, después su responsabilidad, sus entradas y sus peticiones. La colección adjunta permite reproducir las consultas sin reconstruir las URL y cuerpos a mano.')
p('La aplicación utiliza perfiles de Usuarios, autoridades de Autenticación, descubrimiento en Eureka y programación por sesiones en Agenda. Cada servicio conserva su propia base. Los permisos del backend son obligatorios aunque React o Postman permitan escribir una URL.')
p('Se describen los contratos implementados, sus límites y mejoras propuestas. Un punto marcado como propuesta no es una función disponible. Las rutas de integración interna se incluyen para comprender el sistema, no para saltarse la coordinación desde una interfaz.')
ct=p('Contenido')
ct.runs[0].bold=True;ct.runs[0].font.size=Pt(12)
toc=p()
begin=OxmlElement('w:fldChar');begin.set(qn('w:fldCharType'),'begin')
ins=OxmlElement('w:instrText');ins.set(qn('xml:space'),'preserve');ins.text=' TOC \\o "1-2" \\h \\z \\u '
sep=OxmlElement('w:fldChar');sep.set(qn('w:fldCharType'),'separate')
end=OxmlElement('w:fldChar');end.set(qn('w:fldCharType'),'end')
for el in [begin,ins,sep,end]:
    run=OxmlElement('w:r');run.append(el);toc._p.append(run)

h('1 Alcance y estado del sistema')
p('El inventario revisado contiene 165 mapeos de controller de doce servicios de negocio. La colección tiene 209 peticiones: esas rutas más salud, diagnóstico de Eureka y los recursos de prueba de QR. Las variantes de una URL con barra final no se contabilizan como endpoints diferentes.')
p('Eureka es un registro de descubrimiento. Los clientes obtienen la ubicación de un servicio y se comunican directamente con él por HTTP. No se envían las peticiones de negocio al puerto 9099 como si fuera una pasarela. No se requiere el antiguo microservicio Soporte para estos contratos reales.')
table(['Servicio','Base local de Postman','Nombre de descubrimiento'],
 [('Eureka','http://localhost:9099','Servidor de registro sin autorregistro')]+[(TITULOS[s],'http://localhost:'+str(PUERTOS[s]),POR_ID[s]['name']) for s in ORDEN],
 [1.45,1.8,3.75])
p('Estas direcciones solo son valores locales iniciales. Los procesos pueden estar en tu computadora y aun así usar una base remota por la configuración recibida. Revisar DB_URL antes de hacer pruebas que crean, cambian o dan de baja datos.')
h('1 1 Qué fue verificado',2)
p('En la integración previa se ejecutaron 326 pruebas sin fallos ni errores y 18 comprobaciones HTTP integradas. El escenario ejecutó Eureka, Usuarios, Autenticación, Agenda, Inscripciones, Clima y Notificaciones reales. Eventos, Espacios y el proveedor meteorológico fueron simulados en ese escenario; QR, Asistencia, Constancias y los demás contratos cuentan con pruebas de sus módulos. Esto no equivale a una prueba completa de la flota con las bases reales ni de las futuras VM.')
p('Esta entrega documental se contrastó con los controllers, DTO, servicios y reglas de seguridad actuales. No se ejecutó la colección entera contra las bases del equipo para prepararla y no contiene respuestas inventadas presentadas como resultados reales. Los ejemplos son modelos de entrada con variables.')
h('1 2 Qué no debe confundirse',2)
table(['Conceptos','Diferencia operativa'],[
 ('JWT y token QR','El JWT autoriza a la persona o al servicio. El token QR identifica el código que se escanea. Se envían en lugares distintos.'),
 ('Usuario y cuenta','usuarioId identifica el perfil; id de Autenticación identifica las credenciales. No asumir que coinciden.'),
 ('Evento agenda y sesión','Evento describe el catálogo; Agenda define una serie o grupo; sesión es una fecha concreta de esa agenda.'),
 ('Porcentaje y cumple','Porcentaje mide asistencia. cumple también exige fin de sesiones, estados válidos y ausencia de ambigüedades.'),
 ('Posponer y cancelar','POSPUESTO mantiene la sesión requerida; CANCELADO la excluye del total.'),
 ('HTTP exitoso y operación finalizada','Un 202 de correo significa encolado. Un 200 de evaluar clima puede contener ERROR o FUERA_HORIZONTE.')
],[1.7,5.3])

h('2 Preparación compartida')
h('2 1 Configuración y arranque',2)
bullets([
 'Recompilar los proyectos con sus dependencias actuales y volver a empaquetar los JAR si se ejecutan como archivo. Los proyectos del equipo usan versiones Java declaradas en cada pom; varios requieren Java 25. Las comprobaciones previas se ejecutaron con JDK 26.',
 'Configurar una base propia por servicio y ejecutar las migraciones necesarias antes del arranque. No usar DROP para tratar un desacuerdo de contrato ni para corregir columnas antiguas sin respaldo.',
 'Iniciar Eureka y Usuarios; después Autenticación y los demás servicios. El bootstrap del administrador se ejecuta en segundo plano para no bloquear que Autenticación publique sus claves.',
 'Para una base nueva de Autenticación, configurar AUTH_ADMIN_INITIALIZE=true, AUTH_ADMIN_USERNAME y AUTH_ADMIN_PASSWORD con al menos 12 caracteres. Confirmar el login y después desactivar la inicialización. No existe una contraseña inicial pública de la integración.',
 'Los archivos locales .env se cargan desde la carpeta de trabajo de cada proyecto. Las identidades técnicas ya preparadas son distintas y están excluidas de Git. No trasladarlas al código de React ni al archivo de entorno que se comparte por Postman.',
 'Esperar tanto salud como registro utilizable en Eureka. La caché y los latidos introducen un intervalo entre arrancar un proceso y que otro lo descubra. Un estado UP no sustituye una prueba de sus dependencias de negocio.'
])
h('2 2 Migraciones que debe revisar cada responsable',2)
p('Los SQL se conservan en la carpeta sql de Agenda. Son migraciones de versiones previas, no endpoints HTTP. Detener los servicios afectados y revisar el esquema concreto con respaldo antes de aplicarlos. La seguridad y Eureka no requieren agregar columnas de JWT a las tablas de negocio.')
table(['Responsable','Archivo','Finalidad'],[
 ('Agenda','sesiones_pospuestas.sql','Admitir POSPUESTO en estados de agenda y sesiones.'),
 ('Agenda','agenda_clima_notificaciones.sql','Revisión de sesión, evaluación de clima, ubicaciones y cola de avisos.'),
 ('Inscripciones','inscripciones_avisos.sql','Cola persistida de avisos de inscripción.'),
 ('Asistencia','asistencia_por_sesion.sql','Vínculo de asistencia con sesión y correcciones auditadas.'),
 ('Constancias','constancias_revalidacion.sql','Huella y revisiones para revalidar documentos. Se detiene ante duplicados que requieren revisión.'),
 ('Clima','clima_evaluaciones.sql','Evaluaciones por sesión independientes del historial por ciudad.'),
 ('Notificaciones','notificaciones_entregas.sql','Idempotencia, estados de correo y catálogo base.'),
 ('Agenda','unificar_columnas_agenda.sql y variante hibrida','Limpieza histórica. Elegir según el esquema y revisar los datos; no ejecutar ambas por costumbre.')
],[1.1,2.6,3.3])
h('2 3 Seguridad para todos los equipos',2)
p('SeguridadApi configura sesiones sin estado y valida firma RS256, emisor, audiencia, vigencia e identidad. JwtAuthenticationConverter toma el claim roles sin duplicar prefijos. PoliticaAcceso aplica método y ruta. Acceso o Acceso.propioEstricto protege la propiedad de recursos. ErroresSeguridad evita que un rechazo de autorización termine como un 500 genérico.')
table(['Autoridad','Uso inicial acordado en el código'],[
 ('ROLE_ADMIN','Administración de perfiles, cuentas, roles y catálogos, además de operaciones de negocio. No sustituye una identidad técnica en rutas internas.'),
 ('ROLE_ORGANIZADOR y ROLE_DOCENTE','Gestión operativa de eventos, agendas, QR, asistencias y constancias; lectura de especializaciones de Usuarios. Su alcance actual es amplio.'),
 ('ROLE_ESTUDIANTE','Lecturas de catálogo y agenda; inscripción y baja propia; escaneo propio; consultas propias de asistencia y constancias.'),
 ('ROLE_USUARIO y ROLE_INVITADO','Perfil propio, catálogos y agendas, y sus propias notificaciones.'),
 ('SERVICE_*','Contratos técnicos expresamente autorizados. No son roles de alumnos ni el login de un administrador.')
],[2.1,4.9])
p('Los tokens ya emitidos no se revocan inmediatamente al cambiar un rol o dar de baja una cuenta. La expiración declarada predeterminada es 60 segundos y existe tolerancia de reloj. No hay refresh token ni endpoint de logout de servidor. Para una sesión didáctica se puede acordar JWT_EXPIRATION=900 en un entorno de pruebas y volver a iniciar sesión; no desactivar los validadores.')
h('2 4 Llamadas internas y secretos',2)
p('AutenticacionClientes añade Bearer a las llamadas Feign y TokenServicio obtiene y reutiliza temporalmente un token del propio servicio. La URL de emisión y JWKS también se descubren por Eureka de forma predeterminada. Una falta de identidad o de Autenticación no habilita una llamada anónima de respaldo.')
p('Las rutas /interno/agenda añaden X-Coordinacion, cuyo valor debe coincidir en Agenda e Inscripciones. La capa JWT es adicional: conocer X-Coordinacion no concede SERVICE_INSCRIPCIONES. Los cambios de programación humanos deben empezar por las rutas públicas de Agenda para conservar el cerrojo de Inscripciones.')

h('3 Uso de los archivos de Postman')
h('3 1 Importación',2)
bullets([
 'Importar EventoITCH_general.postman_collection.json y EventoITCH_local.postman_environment.json mediante Import de Postman. Seleccionar el entorno EventoITCH local sin credenciales.',
 'Las carpetas están organizadas por microservicio. Dentro se separan consultas, altas, bajas, integración interna y salud. Es una biblioteca de peticiones independientes, no una secuencia de Run para toda la colección.',
 'Revisar las variables de URL. En Postman eureka_url es la base http://localhost:9099 sin /eureka; EUREKA_URL de los procesos backend es diferente y sí termina en /eureka/.',
 'Llenar username y password con una cuenta existente y ejecutar Iniciar sesión. La petición no hereda Bearer. El script guarda token, usuario_actor y roles_actor, y guarda copias auxiliares por tipo de usuario.',
 'Las peticiones humanas usan el token del último login. No se selecciona silenciosamente un token ADMIN guardado cuando se prueba con un alumno. Si falla el login, se limpia token para no reutilizar una sesión anterior.',
 'Tras caducar el token, volver a iniciar sesión. Un campo secreto vacío en el entorno compartido es intencional. Marcarlo como secreto en Postman no sustituye custodiarlo ni autoriza compartir su valor.'
])
h('3 2 Variables que deben entender',2)
table(['Variables','Procedencia o edición'],[
 ('token usuario_actor roles_actor','Se actualizan al iniciar sesión; identifican al actor que llama ahora.'),
 ('usuario_id estudiante_id docente_id','Se capturan de las altas de perfiles; estudiante y docente retornan su usuario anidado. Revisar el destinatario antes de crear credenciales.'),
 ('autenticacion_id rol_id','Cuenta y rol del catálogo de Autenticación. Consultar los roles antes de asignar.'),
 ('categoria_id tipo_espacio_id espacio_id evento_id','Se capturan al crear los recursos. Si se reutilizan existentes, copiar los IDs reales al entorno.'),
 ('agenda_id sesion_id fecha_original sesion_revision','Se capturan de la agenda y de su primera sesión en las respuestas previstas. Para otra sesión seleccionar explícitamente los valores correctos.'),
 ('inscripcion_id qr_id qr_token asistencia_id constancia_id','Se guardan tras altas exitosas. El token QR solo aparece al crear o regenerar, no en el listado de resumen.'),
 ('cliente_servicio secreto_servicio token_servicio','Solo diagnóstico interno. Llenar con una identidad técnica autorizada y obtener su Bearer en el endpoint de servicios.'),
 ('token_service_auth','Vacío por diseño. SERVICE_AUTH se emite dentro del propio Autenticación para bootstrap, no con las credenciales de una persona.'),
 ('coordinacion_token','Valor de X-Coordinacion para pruebas internas; debe coincidir con la configuración de ambos servicios.'),
 ('eureka_user eureka_password','Solo si el registro está protegido con Basic. No son las credenciales del login JWT.'),
 ('fecha_inicio fecha_fin hora_inicio hora_fin','Plan de la agenda. El script propone próximos días solo si las variables están vacías. Editar para el escenario que se desea probar.'),
 ('fecha_sesion fecha_original fecha_reprogramada','Fecha efectiva, clave original y fecha de destino. No reemplazar la original después de mover una sesión.'),
 ('clave_evaluacion clave_aviso','Se inicializan una vez. Mantener la clave al reintentar el mismo contenido; usar otra para una operación nueva.'),
 ('latitud longitud','Valores ilustrativos; registrar las coordenadas reales antes de interpretar una decisión de clima.')
],[3.1,3.9])
p('El entorno inicial deja los IDs vacíos para que no apunten por accidente a una fila del equipo. Deja también vacías todas las contraseñas, secretos y JWT. Los emails de ejemplo terminan en example.invalid y no son destinos de correo.')
h('3 3 Cuerpos archivos y respuestas',2)
p('Para JSON, usar Body > raw > JSON. Las variables numéricas de los ejemplos no llevan comillas en el cuerpo final; las cadenas y fechas sí. No pegar en una entrada todo el JSON de una consulta GET: id, fechas calculadas, sesiones y banderas de baja pueden ser de solo lectura y producir 400.')
p('Para una imagen usar Body > form-data y seleccionar File en la clave indicada. Postman calcula Content-Type y el boundary. Los PNG, JPEG y PDF se guardan como archivo o se ven en Preview; no se interpretan como JSON.')
p('Los scripts post-response capturan IDs únicamente ante respuestas exitosas. No afirman que una petición incorrecta deba devolver siempre 2xx. Si la respuesta no es JSON no intentan convertirla a objeto. Para una baja o un conflicto, leer el código, el cuerpo y el estado del recurso antes de reintentar.')
h('3 4 Códigos de respuesta y diagnóstico',2)
table(['Código','Interpretación práctica'],[
 ('200','Consulta u operación aplicada según el cuerpo. Revisar estados funcionales como ERROR en evaluación de Agenda.'),
 ('201','Alta aceptada. Algunos endpoints idempotentes pueden devolver un registro existente con ese código del controller.'),
 ('202','Trabajo encolado; no equivale a correo entregado.'),
 ('204','Operación sin contenido. No esperar JSON.'),
 ('400','Formato o validación de entrada. Revisar tipos, campos requeridos y fechas.'),
 ('401','JWT ausente, inválido o vencido, o credenciales de servicio incorrectas. No resolverlo consultando otra base.'),
 ('403','El token existe pero no concede el rol o la propiedad. Un ADMIN no reemplaza SERVICE_* en contratos internos.'),
 ('404','Registro o ruta no disponible. Confirmar si el recurso está dado de baja o se usó el endpoint singular equivocado.'),
 ('409','Conflicto de estado, cupo, duplicado, revisión obsoleta, horario o constancia que requiere reemisión.'),
 ('410','QR expirado o código legado que ya no puede usarse en el contrato actual.'),
 ('422','Referencia de negocio no válida, estudiante no apto o intervalo fuera de las reglas de evaluación.'),
 ('502 y 503','Contrato remoto incompatible o dependencia no disponible. Revisar Eureka, identidad técnica, URL y logs; no desactivar seguridad.')
],[.7,6.3])

h('4 Eureka')
h('4 1 Cambios de código antes de utilizarlo',2)
p('El proyecto ya era el servidor de registro. Se añadieron Actuator, SeguridadEureka y configuración de hostname y puerto por entorno. Sigue sin registrarse a sí mismo ni descargar el registro como cliente de negocio. La URL propia de standalone se conserva para evitar tratar un puerto ajeno como un par de replicación.')
p('El perfil local permite el registro sin Basic cuando no se configuraron credenciales. En cloud se exigen EUREKA_USER y EUREKA_PASSWORD de al menos 16 caracteres; la configuración falla si falta una parte. La contraseña del registro se almacena codificada en memoria, no es el JWT de los usuarios.')
p('En los doce clientes se agregaron o completaron dependencias de Eureka y LoadBalancer, metadata de instancia, salud y variables de VM. En Usuarios se corrigió la desactivación del cliente. El objetivo es localizar por nombre lógico y no fijar localhost en todas las comunicaciones.')
h('4 2 Cómo se utiliza en Postman',2)
p('Usar la carpeta 01 Eureka. Consultar primero salud, después /eureka/apps con Accept application/json. El panel web se abre en /. Si se configuró Basic, llenar eureka_user y eureka_password; el script adjunta ese encabezado únicamente a Eureka. No emplear aquí el Bearer del alumno.')
table(['Petición','Uso'],[
 ('GET /','Panel HTML del registro.'),
 ('GET /eureka/apps','Listado de aplicaciones e instancias.'),
 ('GET /eureka/apps/{{servicio_eureka}}','Una aplicación por su nombre registrado, por ejemplo EVENTOITCH-USUARIOS.'),
 ('GET /eureka/apps/{{servicio_eureka}}/{{instancia_eureka}}','Una instancia; copiar su instanceId real.'),
 ('GET /actuator/health','Salud del registro, sin detallar credenciales.'),
 ('GET /actuator/info','Información expuesta por Actuator; puede ser un objeto vacío.')
],[3.5,3.5])
p('Las operaciones de registro, latidos y desregistro las ejecuta el cliente Eureka de cada proceso. No se incluyen peticiones de escritura manual de instancias como una forma de hacer aparecer un servicio saludable.')
h('4 3 Monitoreo y mejoras',2)
bullets([
 'UP significa que la instancia se anuncia como disponible; todavía deben comprobarse sus operaciones de negocio. Los latidos y las cachés tienen tiempos de propagación.',
 'Eureka no sustituye métricas, trazas, alertas ni logs centralizados. No es un API gateway.',
 'En una VM por servicio, INSTANCE_HOST debe ser una IP o DNS alcanzable por las otras VM, no localhost. EUREKA_URL debe apuntar al mismo registro.',
 'En nube proteger el registro y las rutas internas en la red privada y definir TLS para las API expuestas. El código no crea máquinas virtuales ni reglas de firewall.'
])

chapter=5
for s in ORDEN:
    svc=POR_ID[s];es=[R[(s,e['method'],e['path'])] for e in svc['endpoints']]
    h(str(chapter)+' '+TITULOS[s])
    h(str(chapter)+' 1 Cambios de código antes de utilizarlo',2)
    for text in CAMBIOS[s]:p(text)
    p('Archivos para revisar en el proyecto: '+ '; '.join(ARCHIVOS[s])+'. Las rutas abreviadas parten del paquete Java principal, salvo application.properties.')
    h(str(chapter)+' 2 Función y reglas operativas',2)
    p('Base de Postman: {{'+s+'_url}} = http://localhost:'+str(PUERTOS[s])+'. Nombre de descubrimiento: '+svc['name']+'.')
    bullets(REGLAS[s])
    if s=='agenda':
        table(['Columna SQL de agenda','Propiedad JSON'],[(a,b) for a,b in [('evento_id','eventoId'),('espacio_id','espacioId'),('fecha_inicio','fechaInicio'),('fecha_fin','fechaFin'),('hora_inicio','horaInicio'),('hora_fin','horaFin'),('estado_disponibilidad','estadoDisponibilidad'),('inscripcion_inicio','inscripcionInicio'),('inscripcion_fin','inscripcionFin')]], [3.5,3.5])
        p('Estos pares SQL y JSON son normales. La incidencia histórica era tener dos columnas SQL para el mismo dato. La tabla agenda_sesiones sí tiene su propia fecha porque representa una sesión concreta. El DTO acepta fecha antigua como entrada de un día, pero no se debe mezclar con fechaInicio y fechaFin.')
    models=list(dict.fromkeys(e['model'] for e in es if e['model']))
    if s=='agenda':models.insert(models.index('sesion')+1,'posponer')
    if models:
        h(str(chapter)+' 3 Modelos de entrada',2)
        for mod in models:
            h(MODELOS[mod][0],3)
            p(MODELOS[mod][2])
            code(cuerpo(mod))
    h(str(chapter)+' 4 Peticiones de Postman',2)
    for n,e in enumerate(es,1):
        h(str(n)+' '+e['title'],3)
        code(e['method']+' '+url(e))
        p(e['description'])
        p('Permiso: '+permiso(e)+'. Éxito esperado con precondiciones válidas: HTTP '+e['status']+'.')
        if e['params'] and not e['path'].endswith('/servicios/token'):
            p('Params: '+'; '.join(k+'='+v+(' opcional desactivado' if off else ' activo') for k,v,off in e['params'])+'.')
        if e['model']:p('Cuerpo: modelo '+MODELOS[e['model']][0]+'.')
        elif e['service']=='qr' and e['path'].endswith('/escanear'):p('Cuerpo: form-data, imagen como File y estudianteId como Text.')
        elif e['service']=='espacios' and e['path'].endswith('/foto') and e['method']=='PUT':p('Cuerpo: form-data, fotoLugar como File.')
        elif e['path'].endswith('/servicios/token'):p('Cuerpo: x-www-form-urlencoded con grant_type=client_credentials. Authorization: Basic.')
        else:p('No enviar cuerpo.')
        if e['note']:p(e['note'])
    h(str(chapter)+' 5 Salud y diagnóstico',2)
    p('La subcarpeta Salud y diagnóstico incluye GET /actuator/health, /actuator/health/liveness y /actuator/health/readiness, sin Bearer. No deben exponer detalles de contraseña o base. En QR también se incluyen /escanear.html y /escanear.js para la página local.')
    h(str(chapter)+' 6 Qué puede mejorar el responsable',2)
    for tipo,text in MEJORAS[s]:p(tipo+': '+text)
    chapter+=1

h('17 Flujo de trabajo completo')
h('17 1 Preparar identidades y catálogos',2)
bullets([
 'Confirmar Eureka, salud y descubrimiento. Verificar el administrador inicial y hacer login como ADMIN; usuario_actor representa al administrador actual.',
 'Crear un Estudiante con email y número de control de prueba únicos. Conservar estudiante_id y usuario_id de ese perfil. Registrar sus credenciales con ADMIN, usando usuario_id y un username nuevo.',
 'Crear o consultar la categoría y el tipo de espacio. Crear un espacio disponible con capacidad suficiente y esAlAireLibre coherente.',
 'Crear Evento con esos IDs. El organizador debe existir y tener autoridad en Autenticación. Un ADMIN autenticado puede ser organizador de la prueba, usando su usuarioId real.',
 'Crear Agenda con rango y horas coherentes, publicada y ventana de inscripción abierta. Revisar las sesiones y guardar sus IDs, fechaOriginal y revisión.'
])
h('17 2 Inscribir y registrar asistencia',2)
bullets([
 'Hacer login con el alumno. token cambia al del alumno; no se conserva un ADMIN oculto en las consultas humanas. POST Inscripciones usa su estudiante_id y la agenda elegida.',
 'Si la respuesta queda EN_LISTA_ESPERA, no probar asistencia como si ya estuviera confirmada. Revisar capacidad y promoción con el personal.',
 'El personal puede generar QR por evento. Si ya existe, usarlo o regenerarlo deliberadamente con PUT para obtener un nuevo token bruto. La imagen se puede descargar y utilizar como archivo en /escanear.',
 'El alumno registra por QR el día de la sesión y dentro del horario real. JWT va en Authorization y token de QR en JSON, o imagen en multipart. No intercambiarlos.',
 'Repetir la misma asistencia devuelve registradaAhora=false cuando ya estaba registrada válidamente. Eso evita duplicados y no es un error.',
 'Consultar el resumen de Asistencia. Para la constancia deben terminar todas las sesiones requeridas y no quedar estados pendientes ni registros ambiguos.'
])
p('Las fechas iniciales de la colección son futuras para no crear por accidente una sesión histórica. Por eso la validación QR y emisión de constancia no se completan de inmediato con esos valores. Para probar el ciclo completo de forma controlada usar sesiones y registros de prueba autorizados en el tiempo que corresponde, o las pruebas automatizadas; no fabricar asistencias en una base real para obtener el 100 %.')
h('17 3 Posposición y cancelación por clima',2)
p('Si una sesión del lunes se pospone, su estado pasa a POSPUESTO y conserva su id y fechaOriginal. La del martes sigue RESERVADO. El personal revalida otra fecha para la del lunes mediante PUT de sesión, con nueva fecha y RESERVADO; Inscripciones verifica que el alumno y el espacio no choquen. Actualizar fecha_original con la nueva fecha sería un error: esa variable sigue apuntando al lunes original.')
p('Si la sesión se cancela definitivamente antes de iniciar, CANCELADO la excluye del total requerido. Por ejemplo, con cinco sesiones el alumno necesita cinco asistencias; si una se cancela definitivamente, quedan cuatro y cuatro asistencias válidas equivalen a 100 %. Si se pospone en vez de cancelar, siguen existiendo cinco requeridas y la constancia permanece bloqueada hasta resolver la pendiente.')
p('Evaluar Clima no siempre pospone: puede detectar SIN_RIESGO, omitir un evento bajo techo, informar falta de coordenadas o no tener cobertura suficiente. Ninguna de esas situaciones autoriza a asumir una cancelación o inventar otra fecha.')
h('17 4 Cancelar programación y retirar el evento',2)
p('Primero ejecutar PUT de Agenda por evento para cerrar convocatoria y cancelar sesiones futuras de todas sus agendas. Consultar su resultado y el historial. Después, si también se desea retirar el catálogo, usar DELETE de Eventos. La respuesta perdida se investiga consultando el estado antes de repetir; no hay una transacción distribuida que incluya automáticamente todos los servicios.')
p('No utilizar PUT estado=CANCELADO de Eventos como sustituto: el código actual lo rechaza con 409 mientras el evento está activo. La cancelación de Agenda conserva las sesiones que ya iniciaron y sus asistencias.')
h('17 5 Emitir y revalidar una constancia',2)
p('El personal consulta el resumen: totalSesiones debe ser mayor que cero, cumple debe ser true y registrosPorRevisar debe ser cero. POST de Constancias genera o recupera el documento válido. El alumno descarga solo su PDF. Si luego cambia una asistencia o una programación relevante, la huella difiere y el documento requiere reemisión; no se cambia el porcentaje escribiendo el cuerpo de Constancias.')
h('17 6 Revisar avisos y correo',2)
p('Un cambio puede estar confirmado aunque Notificaciones esté caído. Agenda o Inscripciones conservan su cola y reintentan la entrega. El alumno consulta el buzón con usuario_actor. Enviar correo es una acción separada: 202 indica pendiente, ENVIADO confirma aceptación de SMTP e INCIERTO obliga a revisar antes de reenviar.')

h('18 Casos de validación para el equipo')
p('Preparar datos separados por caso y anotar actor, entrada, estado previo y resultado real. Los siguientes resultados son expectativas derivadas del código; la colección no los ejecuta automáticamente como una batería destructiva.')
table(['Caso','Resultado a comprobar'],[
 ('Sin JWT o JWT vencido','401 en API de negocio; salud pública sigue consultable. Renovar login, no desactivar seguridad.'),
 ('Alumno crea un evento o modifica agenda','403; la interfaz oculta componentes, pero la API también debe impedirlo.'),
 ('Alumno usa ID de otro alumno','403 en operaciones con propiedad; en algunos recursos el servicio puede devolver primero 404 o un conflicto por su estado. No debe entregar datos ajenos.'),
 ('Cuenta General con un rol de organizador válido','Eventos admite su autoridad si el perfil está activo; la categoría sola no concede acceso.'),
 ('Perfil inactivo intenta nuevo login','No se emite un JWT nuevo. Los ya emitidos siguen su ciclo de expiración.'),
 ('Cupo lleno y después una baja','Nuevo registro queda en espera; la baja libera lugar y la promoción respeta la cola y horarios.'),
 ('Alumno tiene otro horario confirmado','Alta o reprogramación conflictiva debe rechazarse, no ocupar dos sesiones incompatibles.'),
 ('Se rota el QR','El token anterior deja de ser válido. Listar el hash no recupera un token que sirva para validar.'),
 ('Se repite el mismo escaneo','Se conserva una asistencia por alumno y sesión; registradaAhora distingue el reintento.'),
 ('Dos sesiones en un día','Se requieren dos registros por sesión; contar solo fechas no basta.'),
 ('Se pospone una sesión de cinco','Conserva cinco requeridas, libera el espacio pendiente y bloquea cumple. Las otras fechas no cambian.'),
 ('Se cancela definitivamente una sesión futura','Quedan cuatro requeridas. No se borra la historia de una sesión ya iniciada.'),
 ('Clima responde sin datos o falla','No se cambia la sesión a cancelada. Revisar ERROR, reintento y cobertura.'),
 ('Respuesta climática de una revisión anterior','La sesión no se modifica con datos obsoletos; revisar OBSOLETA o el 409 de revisión.'),
 ('Notificaciones se cae y después regresa','La operación de negocio permanece y el mismo aviso se entrega sin otra fila por la misma clave.'),
 ('Se reutiliza una clave con contenido distinto','409; no sobrescribir silenciosamente un aviso o evaluación ya identificados.'),
 ('SMTP pierde confirmación','INCIERTO y revisión manual, sin promesa de entrega exactamente una vez.'),
 ('100 por ciento pero sesión no terminada','cumple=false; la constancia no debe adelantarse al cierre real.'),
 ('Se corrige asistencia después de emitir PDF','La huella invalida la descarga vigente hasta reemitir. El archivo descargado previamente no desaparece.'),
 ('Se inicia un servicio en otra VM','Eureka anuncia dirección alcanzable y las llamadas por nombre funcionan sin URL localhost fija.')
],[2.6,4.4])
h('18 1 Aspectos transversales por revisar',2)
bullets([
 'La política de staff actual permite operaciones amplias sobre eventos de otros organizadores. Si el producto requiere propiedad por organizador o por grupo, agregar autorización de recurso antes de construir solo filtros de interfaz.',
 'validarConvocatoria compara el orden de las fechas de inscripción, pero no obliga a cerrarla antes de la primera sesión. Acordar si se permiten altas después de sesiones transcurridas y evitar usar esa flexibilidad para fabricar cumplimiento.',
 'Uniformar la zona de las marcas de auditoría: varias reglas de negocio usan America/Mexico_City, mientras ultimoAcceso o fechaEmision incluyen llamadas LocalDateTime.now sin zona explícita. Sincronizar los relojes de las VM.',
 'Unificar cuerpos de error, validaciones, paginación y códigos de conflicto. No todos los endpoints heredados devuelven la misma estructura de errores ni usan los mismos nombres JSON.',
 'No eliminar contratos o columnas de forma aislada. Un cambio de DTO, enum o ruta debe probarse con sus consumidores y sus claves históricas.'
])

h('19 Preparación de una VM por microservicio')
p('El perfil cloud exige variables de base propia y ubicación de la instancia. El código prepara los clientes y registro, pero no prueba direcciones de VM que todavía no están configuradas. Una IP privada sirve solo si existe red y reglas que permitan llegar a los puertos necesarios.')
table(['Variable','Dónde y para qué'],[
 ('SPRING_PROFILES_ACTIVE=cloud','En cada proceso desplegado. No trasladar un perfil local de pruebas a producción por costumbre.'),
 ('INSTANCE_HOST y SERVER_PORT','IP o DNS y puerto de esa VM. En servicios cliente, nunca anunciar localhost para que otro proceso remoto lo use.'),
 ('EUREKA_URL','Registro compartido, terminado en /eureka/. Incluir Basic en la configuración privada si se requiere.'),
 ('EUREKA_USER y EUREKA_PASSWORD','Solo para proteger el registro en Eureka; mínimo 16 caracteres para la contraseña de cloud.'),
 ('DB_URL DB_USERNAME DB_PASSWORD','Base propia. No reutilizar el permiso de lectura de otra base para suplir un cliente HTTP caído.'),
 ('AUTH_CLIENT_SECRET','Secreto exclusivo de ese servicio. Correspondencia AUTH_<SERVICIO>_SECRET en Autenticación.'),
 ('JWT_ISSUER JWT_AUDIENCE','Deben coincidir en la flota si se personalizan. No sustituirlos solo en un módulo.'),
 ('JWT_PRIVATE_KEY_PATH JWT_PUBLIC_KEY_PATH','En Autenticación, con almacenamiento persistente y respaldo. Los otros servicios verifican claves públicas.'),
 ('CORS_ALLOWED_ORIGINS','Origen real HTTPS de React, sin abrir todos los orígenes por comodidad.'),
 ('URL explícita de un cliente','Opcional. Si se configura, ese cliente omite Eureka para esa comunicación; documentar cualquier excepción.')
],[2.3,4.7])
p('Mantener el registro y contratos internos en la red privada, configurar TLS donde se expongan APIs y proporcionar almacenamiento persistente a fotografías y claves. Eureka no elimina la necesidad de DNS, conectividad ni credenciales correctas.')

h('20 Fuentes y comprobación documental')
p('La referencia principal de rutas y parámetros son los controllers y DTO de los proyectos locales revisados. Se consultaron los servicios y repositorios para explicar reglas, historia, idempotencia y límites. Las notas de integración anteriores sirven de contexto; el manual antiguo que todavía usa Soporte y consultas directas a Usuarios ya no describe esta versión.')
p('Referencias de implementación por proyecto: src/main/java de los paquetes principales, clases señaladas al inicio de cada capítulo, application.properties y perfiles cloud. Migraciones y pruebas de sesiones están en Agenda/sql y los archivos de prueba de los respectivos módulos.')
p('Referencias de herramientas: documentación oficial de Postman para importación, colecciones y scripts post-response; documentación de Spring Security para JWT y de Spring Cloud Netflix para descubrimiento y salud.')
code('https://learning.postman.com/docs/getting-started/importing-and-exporting/importing-data/')
code('https://learning.postman.com/docs/use/use-collections/create-collections/')
code('https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html')
code('https://docs.spring.io/spring-cloud-netflix/reference/spring-cloud-netflix.html')
p('Los archivos exportados no contienen contraseñas reales, secretos de cliente, JWT emitidos ni claves privadas. La validación de esta entrega incluye cobertura de las 165 rutas, estructura de colección y entorno, coherencia de variables y revisión visual del Word. Las pruebas nuevas de Postman deben ejecutarse conscientemente sobre los datos que el equipo destine a ese fin.')

OUT.mkdir(exist_ok=True)
doc.save(DEST)
print(str(DEST))
print('Parrafos',len(doc.paragraphs),'Tablas',len(doc.tables),'Palabras aproximadas',sum(len(x.text.split()) for x in doc.paragraphs))
