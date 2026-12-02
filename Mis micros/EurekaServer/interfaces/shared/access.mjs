// Estos datos solo adaptan la interfaz. Las API verifican firma, permisos y propiedad.
export function accessFromToken(token){
 let claims={};
 try{claims=JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(token.split('.')[1].replace(/-/g,'+').replace(/_/g,'/')),c=>c.charCodeAt(0))));}catch{}
 const roles=Array.isArray(claims.roles)?claims.roles:[];
 const expired=typeof claims.exp!=='number'||claims.exp*1000<=Date.now();
 const service=claims.tipo==='service'||roles.some(r=>String(r).startsWith('SERVICE_'));
 const valid=!expired&&!service&&Number.isSafeInteger(claims.usuarioId)&&claims.usuarioId>0;
 const staff=valid&&roles.some(r=>['ROLE_ADMIN','ROLE_DOCENTE','ROLE_ORGANIZADOR'].includes(r));
 const student=valid&&roles.includes('ROLE_ESTUDIANTE');
 return {staff,student,ownStudentId:student&&!staff?String(claims.usuarioId):'',canEnroll:staff||student,canScan:staff||student,
  label:!valid?'Sesión no válida':staff?(roles.includes('ROLE_ADMIN')?'Administrador':roles.includes('ROLE_DOCENTE')?'Docente':'Organizador'):student?'Estudiante':'Consulta'};
}
