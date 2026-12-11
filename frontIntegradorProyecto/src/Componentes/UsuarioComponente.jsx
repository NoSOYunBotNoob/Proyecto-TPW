import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { getUsuario, getEstudiante, getDocente, guardarUsuario, guardarEstudiante, guardarDocente, updateUsuario, updateEstudiante, updateDocente, guardarFoto } from '../services/UsuarioService';
import { obtenerMensajeError } from '../services/SesionService';
import Cabecera from './comunes/CabeceraPagina';
import Campos from './comunes/CamposFormulario';
import { campo } from './comunes/formatos';
export default function UsuarioComponente() {
  const {
      id
    } = useParams(),
    navegar = useNavigate(),
    [form, setForm] = useState({
      tipo: 'GENERAL_INVITADO',
      nombre: '',
      apellidos: '',
      email: '',
      telefono: '',
      numeroControl: '',
      rfc: ''
    }),
    [cargando, setCargando] = useState(Boolean(id)),
    [busy, setBusy] = useState(false),
    [error, setError] = useState(''),
    [creado, setCreado] = useState(null),
    [foto, setFoto] = useState(null),
    [asignarOrganizador, setAsignarOrganizador] = useState(false);
  useEffect(() => {
    if (!id) return undefined;
    let activo = true;
    getUsuario(id).then(async ({
      data: usuario
    }) => {
      const tipo = usuario.tipoUsuario.startsWith('ESTUDIANTE') ? 'ESTUDIANTE' : usuario.tipoUsuario.startsWith('DOCENTE') ? 'DOCENTE' : usuario.tipoUsuario;
      let academico = {};
      if (tipo === 'ESTUDIANTE') academico = (await getEstudiante(id)).data;
      if (tipo === 'DOCENTE') academico = (await getDocente(id)).data;
      if (activo) setForm({
        ...usuario,
        tipo,
        telefono: usuario.telefono || '',
        numeroControl: academico.numeroControl || '',
        rfc: academico.rfc || ''
      });
    }).catch(e => {
      if (activo) setError(obtenerMensajeError(e));
    }).finally(() => {
      if (activo) setCargando(false);
    });
    return () => {
      activo = false;
    };
  }, [id]);
  async function guardar(e) {
    e.preventDefault();
    if (busy) return;
    setBusy(true);
    setError('');
    try {
      if (foto && (!['image/jpeg', 'image/png', 'image/gif'].includes(foto.type) || foto.size > 5 * 1024 * 1024)) throw Error('Selecciona JPG, PNG o GIF de hasta 5 MB.');
      let persona = creado;
      if (!persona) {
        const usuario = {
          nombre: form.nombre.trim(),
          apellidos: form.apellidos.trim(),
          email: form.email.trim(),
          telefono: form.telefono.trim() || null,
          ...(!id && form.tipo === 'ADMINISTRADOR' ? { tipoUsuario: 'ADMINISTRADOR' } : {})
        };
        const body = form.tipo === 'ESTUDIANTE' ? {
          numeroControl: form.numeroControl,
          usuario
        } : form.tipo === 'DOCENTE' ? {
          rfc: form.rfc.trim().toUpperCase(),
          usuario
        } : usuario;
        const response = await (id ? form.tipo === 'ESTUDIANTE' ? updateEstudiante(id, body) : form.tipo === 'DOCENTE' ? updateDocente(id, body) : updateUsuario(id, body) : form.tipo === 'ESTUDIANTE' ? guardarEstudiante(body) : form.tipo === 'DOCENTE' ? guardarDocente(body) : guardarUsuario(body));
        persona = response.data.usuario || response.data;
        if (!persona.usuarioId) throw Error('La respuesta no contiene la referencia de la persona. Revisa Usuarios antes de repetir el alta.');
        if (!id) setCreado(persona);
      }
      if (foto) await guardarFoto(persona.usuarioId, foto);
      if (id) navegar('/usuarios', {
        state: {
          mensaje: 'Persona actualizada.'
        }
      });else navegar('/registroautenticacion?usuarioId=' + persona.usuarioId + (form.tipo !== 'ADMINISTRADOR' && asignarOrganizador ? '&organizador=1' : ''), {
        state: {
          personaCreada: true
        }
      });
    } catch (e) {
      setError(obtenerMensajeError(e));
    } finally {
      setBusy(false);
    }
  }
  const campos = [campo('tipo', 'Tipo de persona', 'select', {
    deshabilitado: Boolean(id || creado),
    opciones: [...(id && form.tipo === 'ADMINISTRADOR' ? [{
      valor: 'ADMINISTRADOR',
      texto: 'Administrador (tipo existente)'
    }] : []), {
      valor: 'GENERAL_INVITADO',
      texto: 'Persona general / invitada'
    }, {
      valor: 'ESTUDIANTE',
      texto: 'Estudiante'
    }, {
      valor: 'DOCENTE',
      texto: 'Docente'
    }, ...(!id ? [{
      valor: 'ADMINISTRADOR',
      texto: 'Administrador'
    }] : [])]
  }), campo('nombre', 'Nombre', 'text', {
    maxLength: 100
  }), campo('apellidos', 'Apellidos', 'text', {
    maxLength: 150
  }), campo('email', 'Correo electrónico', 'email', {
    maxLength: 254
  }), campo('telefono', 'Teléfono', 'tel', {
    requerido: false,
    pattern: '[0-9]{10}',
    maxLength: 10
  }), ...(form.tipo === 'ESTUDIANTE' ? [campo('numeroControl', 'Número de control', 'text', {
    pattern: '[0-9]{8}',
    maxLength: 8
  })] : form.tipo === 'DOCENTE' ? [campo('rfc', 'RFC', 'text', {
    pattern: '[A-Za-z0-9]{13}',
    maxLength: 13
  })] : [])];
  return <main className='ei-main'><Cabecera seccion={id ? 'Comunidad' : 'Alta administrativa'} titulo={id ? 'Editar usuario' : 'Registrar usuario'} />{error && <p className='alert alert-danger' role='alert'>{error}</p>}{creado && <p className='alert alert-info'>La persona #{creado.usuarioId} ya se guardó. Puedes reintentar la fotografía sin duplicarla o continuar con sus credenciales.</p>}{cargando ? <p role='status'>Cargando persona…</p> : <form className='card' onSubmit={guardar}><div className='card-body'><fieldset className='border-0 p-0' disabled={busy || Boolean(creado)}><Campos campos={campos} valor={form} onChange={setForm} />{!id && form.tipo !== 'ADMINISTRADOR' && <div className='form-check mt-3'><input id='check-organizador' className='form-check-input' type='checkbox' checked={asignarOrganizador} onChange={e => setAsignarOrganizador(e.target.checked)} /><label className='form-check-label' htmlFor='check-organizador'>Organizador</label></div>}</fieldset><label className='form-label mt-3' htmlFor='foto-alta'>Fotografía opcional · JPG, PNG o GIF, hasta 5 MB</label><input id='foto-alta' type='file' className='form-control' accept='image/jpeg,image/png,image/gif' disabled={busy} onChange={e => setFoto(e.target.files[0] || null)} /><div className='ei-actions mt-4'><button className='btn btn-primary' disabled={busy}>{busy ? 'Guardando…' : id ? 'Guardar cambios' : creado ? 'Reintentar foto y continuar' : 'Guardar y crear acceso'}</button>{creado && <Link className='btn btn-outline-primary' to={'/registroautenticacion?usuarioId=' + creado.usuarioId + (form.tipo !== 'ADMINISTRADOR' && asignarOrganizador ? '&organizador=1' : '')}>Continuar sin fotografía</Link>}<Link className='btn btn-outline-secondary' to='/usuarios'>Volver a usuarios</Link></div></div></form>}</main>;
}
