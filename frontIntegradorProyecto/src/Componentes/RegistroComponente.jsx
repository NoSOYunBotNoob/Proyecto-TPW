import { useState } from 'react'
import { Link } from 'react-router-dom'
import { registrarCuenta } from '../services/AutenticacionService'
import { obtenerMensajeError } from '../services/SesionService'

const TIPOS_REGISTRO = [
  { valor: 'ESTUDIANTE', texto: 'Estudiante' },
  { valor: 'DOCENTE', texto: 'Docente' },
  { valor: 'GENERAL_INVITADO', texto: 'Persona general / invitada' },
]

const ETIQUETA_TIPO = {
  ESTUDIANTE: 'Estudiante',
  DOCENTE: 'Docente',
  GENERAL_INVITADO: 'Persona general / invitada',
}

const ESTADO_INICIAL = {
  tipoUsuario: 'ESTUDIANTE',
  nombre: '',
  apellidos: '',
  email: '',
  telefono: '',
  numeroControl: '',
  rfc: '',
  username: '',
  password: '',
  confirmacion: '',
  solicitaOrganizador: false,
}

export default function RegistroComponente() {
  const [form, setForm] = useState(ESTADO_INICIAL)
  const [error, setError] = useState('')
  const [cuentaInactiva, setCuentaInactiva] = useState(false)
  const [enviando, setEnviando] = useState(false)
  const [registrado, setRegistrado] = useState(null)

  function actualizar(campo, valor) {
    setForm((prev) => {
      if (campo === 'tipoUsuario') {
        return {
          ...prev,
          tipoUsuario: valor,
          numeroControl: valor === 'ESTUDIANTE' ? prev.numeroControl : '',
          rfc: valor === 'DOCENTE' ? prev.rfc : '',
        }
      }
      return { ...prev, [campo]: valor }
    })
  }

  async function enviar(event) {
    event.preventDefault()
    if (enviando) return
    setError('')
    setCuentaInactiva(false)

    const nombre = form.nombre.trim()
    const apellidos = form.apellidos.trim()
    const email = form.email.trim()
    const telefono = form.telefono.trim()
    const numeroControl = form.numeroControl.trim()
    const rfc = form.rfc.trim().toUpperCase()
    const username = form.username.trim()

    if (!nombre || !apellidos || !email || !username) {
      setError('Completa todos los campos obligatorios.')
      return
    }
    if (telefono && !/^[0-9]{10}$/.test(telefono)) {
      setError('El teléfono debe contener exactamente 10 dígitos.')
      return
    }
    if (form.tipoUsuario === 'ESTUDIANTE' && !/^[0-9]{8}$/.test(numeroControl)) {
      setError('El número de control debe contener exactamente 8 dígitos.')
      return
    }
    if (form.tipoUsuario === 'DOCENTE' && !/^[A-Za-z0-9]{13}$/.test(rfc)) {
      setError('El RFC debe contener exactamente 13 caracteres alfanuméricos.')
      return
    }
    if (form.password.length < 8 || form.password.length > 72) {
      setError('La contraseña debe contener entre 8 y 72 caracteres.')
      return
    }
    if (new TextEncoder().encode(form.password).length > 72) {
      setError('La contraseña excede el límite de 72 bytes UTF-8.')
      return
    }
    if (form.password !== form.confirmacion) {
      setError('Las contraseñas no coinciden.')
      return
    }

    setEnviando(true)
    try {
      const { data } = await registrarCuenta({
        tipoUsuario: form.tipoUsuario,
        nombre,
        apellidos,
        email,
        telefono: telefono || null,
        numeroControl: form.tipoUsuario === 'ESTUDIANTE' ? numeroControl : null,
        rfc: form.tipoUsuario === 'DOCENTE' ? rfc : null,
        username,
        password: form.password,
        solicitaOrganizador: form.solicitaOrganizador,
      })
      setRegistrado(data)
      setForm(ESTADO_INICIAL)
    } catch (requestError) {
      const mensaje = obtenerMensajeError(requestError, 'No fue posible completar el registro.')
      const esInactiva = /inactiva/i.test(mensaje) && /administrador|reactivar/i.test(mensaje)
      setCuentaInactiva(esInactiva)
      setError(mensaje)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <main className='login-page'>
      <section className='registro-card card' aria-labelledby='registro-title'>
        <div className='card-body p-4 p-md-5'>
          <div className='login-brand mb-3'><span>EI</span></div>
          <p className='ei-eyebrow mb-2'>Registro público</p>
          <h1 id='registro-title' className='h2 mb-2'>Crear cuenta en EventoITCH</h1>

          {registrado ? (
            <div className='mt-3'>
              <div className='alert alert-success' role='status'>
                <p className='fw-semibold mb-1'>Cuenta creada correctamente</p>
                <p className='mb-0'>{registrado.mensaje || 'Tu cuenta fue registrada y queda pendiente de aprobación por un administrador.'}</p>
              </div>
              <dl className='ei-facts my-4'>
                <div>
                  <dt>Usuario</dt>
                  <dd>{registrado.username}</dd>
                </div>
                <div>
                  <dt>Perfil</dt>
                  <dd>{ETIQUETA_TIPO[registrado.tipoUsuario] || registrado.tipoUsuario}</dd>
                </div>
                <div>
                  <dt>Correo</dt>
                  <dd>{registrado.email}</dd>
                </div>
                <div>
                  <dt>Estado de cuenta</dt>
                  <dd>Pendiente de aprobación</dd>
                </div>
                {registrado.solicitudOrganizador === 'PENDIENTE' && (
                  <div>
                    <dt>Solicitud de organizador</dt>
                    <dd>Pendiente (decisión independiente)</dd>
                  </div>
                )}
              </dl>
              <p className='text-secondary small mb-4'>
                Ya puedes iniciar sesión para consultar tu perfil o solicitar ser organizador desde tu cuenta. Las funciones de tu perfil se habilitarán cuando un administrador apruebe tu cuenta.
              </p>
              <div className='ei-actions'>
                <Link className='btn btn-primary' to='/login'>Ir a iniciar sesión</Link>
                <Link className='btn btn-outline-secondary' to='/'>Volver al inicio</Link>
              </div>
            </div>
          ) : (
            <>
              <p className='text-secondary mb-4'>
                Registra tus datos personales, tu perfil institucional y tus credenciales de acceso. Toda cuenta nueva comienza pendiente de aprobación.
              </p>

              {error && (
                <div className={cuentaInactiva ? 'alert alert-warning' : 'alert alert-danger'} role='alert'>
                  {cuentaInactiva && <p className='fw-semibold mb-1'>Cuenta inactiva existente</p>}
                  <p className='mb-0'>{error}</p>
                </div>
              )}

              <form onSubmit={enviar}>
                <fieldset className='ei-form-section' disabled={enviando}>
                  <legend>Perfil y datos personales</legend>
                  <div className='row g-3'>
                    <div className='col-12'>
                      <label className='form-label' htmlFor='reg-tipo'>Tipo de perfil</label>
                      <select
                        id='reg-tipo'
                        className='form-select'
                        value={form.tipoUsuario}
                        onChange={(event) => actualizar('tipoUsuario', event.target.value)}
                        required
                      >
                        {TIPOS_REGISTRO.map((opcion) => (
                          <option key={opcion.valor} value={opcion.valor}>{opcion.texto}</option>
                        ))}
                      </select>
                    </div>
                    <div className='col-md-6'>
                      <label className='form-label' htmlFor='reg-nombre'>Nombre</label>
                      <input
                        id='reg-nombre'
                        type='text'
                        autoComplete='given-name'
                        className='form-control'
                        maxLength='100'
                        value={form.nombre}
                        onChange={(event) => actualizar('nombre', event.target.value)}
                        required
                      />
                    </div>
                    <div className='col-md-6'>
                      <label className='form-label' htmlFor='reg-apellidos'>Apellidos</label>
                      <input
                        id='reg-apellidos'
                        type='text'
                        autoComplete='family-name'
                        className='form-control'
                        maxLength='150'
                        value={form.apellidos}
                        onChange={(event) => actualizar('apellidos', event.target.value)}
                        required
                      />
                    </div>
                    <div className='col-md-7'>
                      <label className='form-label' htmlFor='reg-email'>Correo electrónico</label>
                      <input
                        id='reg-email'
                        type='email'
                        autoComplete='email'
                        className='form-control'
                        maxLength='254'
                        value={form.email}
                        onChange={(event) => actualizar('email', event.target.value)}
                        required
                      />
                    </div>
                    <div className='col-md-5'>
                      <label className='form-label' htmlFor='reg-telefono'>Teléfono (opcional)</label>
                      <input
                        id='reg-telefono'
                        type='tel'
                        autoComplete='tel'
                        className='form-control'
                        pattern='[0-9]{10}'
                        maxLength='10'
                        placeholder='10 dígitos'
                        value={form.telefono}
                        onChange={(event) => actualizar('telefono', event.target.value)}
                      />
                    </div>
                    {form.tipoUsuario === 'ESTUDIANTE' && (
                      <div className='col-12'>
                        <label className='form-label' htmlFor='reg-control'>Número de control</label>
                        <input
                          id='reg-control'
                          type='text'
                          inputMode='numeric'
                          className='form-control'
                          pattern='[0-9]{8}'
                          maxLength='8'
                          placeholder='8 dígitos'
                          value={form.numeroControl}
                          onChange={(event) => actualizar('numeroControl', event.target.value)}
                          required
                        />
                      </div>
                    )}
                    {form.tipoUsuario === 'DOCENTE' && (
                      <div className='col-12'>
                        <label className='form-label' htmlFor='reg-rfc'>RFC</label>
                        <input
                          id='reg-rfc'
                          type='text'
                          className='form-control'
                          pattern='[A-Za-z0-9]{13}'
                          maxLength='13'
                          placeholder='13 caracteres alfanuméricos'
                          value={form.rfc}
                          onChange={(event) => actualizar('rfc', event.target.value.toUpperCase())}
                          required
                        />
                      </div>
                    )}
                  </div>
                </fieldset>

                <fieldset className='ei-form-section' disabled={enviando}>
                  <legend>Credenciales de acceso</legend>
                  <div className='row g-3'>
                    <div className='col-12'>
                      <label className='form-label' htmlFor='reg-username'>Nombre de usuario</label>
                      <input
                        id='reg-username'
                        type='text'
                        autoComplete='username'
                        className='form-control'
                        maxLength='100'
                        value={form.username}
                        onChange={(event) => actualizar('username', event.target.value)}
                        required
                      />
                    </div>
                    <div className='col-md-6'>
                      <label className='form-label' htmlFor='reg-password'>Contraseña</label>
                      <input
                        id='reg-password'
                        type='password'
                        autoComplete='new-password'
                        className='form-control'
                        minLength='8'
                        maxLength='72'
                        value={form.password}
                        onChange={(event) => actualizar('password', event.target.value)}
                        required
                      />
                    </div>
                    <div className='col-md-6'>
                      <label className='form-label' htmlFor='reg-confirmacion'>Confirmar contraseña</label>
                      <input
                        id='reg-confirmacion'
                        type='password'
                        autoComplete='new-password'
                        className='form-control'
                        minLength='8'
                        maxLength='72'
                        value={form.confirmacion}
                        onChange={(event) => actualizar('confirmacion', event.target.value)}
                        required
                      />
                    </div>
                    <div className='col-12'>
                      <div className='form-check mt-1'>
                        <input
                          id='reg-organizador'
                          className='form-check-input'
                          type='checkbox'
                          checked={form.solicitaOrganizador}
                          onChange={(event) => actualizar('solicitaOrganizador', event.target.checked)}
                        />
                        <label className='form-check-label' htmlFor='reg-organizador'>
                          Quiero solicitar ser organizador (se evalúa por separado después de aprobar la cuenta)
                        </label>
                      </div>
                    </div>
                  </div>
                </fieldset>

                <button className='btn btn-primary w-100 mt-2' type='submit' disabled={enviando}>
                  {enviando ? 'Registrando cuenta…' : 'Crear cuenta'}
                </button>
              </form>

              <div className='d-flex justify-content-between align-items-center flex-wrap gap-2 mt-3'>
                <Link to='/login'>¿Ya tienes cuenta? Inicia sesión</Link>
                <Link to='/'>Volver al inicio</Link>
              </div>
            </>
          )}
        </div>
      </section>
    </main>
  )
}
