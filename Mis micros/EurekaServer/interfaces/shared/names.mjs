const endpoints={eventoId:['eventos','/api/evento/'],espacioId:['espacios','/api/espacio/'],estudianteId:['usuarios','/api/estudiantes/']};
export const isNamedRelation = key => Object.hasOwn(endpoints,key);

export function extractName(key,data,id){
 if(key==='estudianteId'){
  const user=data?.usuario;
  if(!user||String(user.usuarioId)!==String(id))return '';
  return [user.nombre,user.apellidos].filter(v=>typeof v==='string'&&v.trim()).map(v=>v.trim()).join(' ');
 }
 return typeof data?.nombre==='string'?data.nombre.trim():typeof data?.titulo==='string'?data.titulo.trim():'';
}

// Caché en memoria de una sola cuenta. Nunca usa credenciales de servicio.
export function createNameResolver(call){
 const pending=new Map();let self;
 return function resolve(key,id){
  if(!endpoints[key]||!Number.isSafeInteger(Number(id))||Number(id)<=0)return Promise.resolve({label:'Nombre no disponible',status:'missing'});
  const cacheKey=`${key}:${id}`;
  if(!pending.has(cacheKey))pending.set(cacheKey,(async()=>{
   const [service,path]=endpoints[key];
   try{
    let data;
    try{data=await call(service,path+id)}catch(error){
     // Las cuentas de estudiante sólo pueden consultar su propio perfil.
     if(key!=='estudianteId'||!String(error.message).startsWith('403:'))throw error;
     self??=call('usuarios','/api/estudiantes/me');
     data=await self;
    }
    const label=extractName(key,data,id);
    return label?{label,status:'ready'}:{label:'Nombre no disponible',status:'missing'};
   }catch(error){
    return {label:'Nombre no disponible',status:'error',reason:String(error.message).startsWith('403:')?'Tu cuenta no tiene permiso para consultar este nombre.':'No se pudo consultar el nombre. Comprueba el servicio relacionado.'};
   }
  })());
  return pending.get(cacheKey);
 };
}
