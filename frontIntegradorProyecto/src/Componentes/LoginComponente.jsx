import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { iniciarSesion } from '../services/AutenticacionService'
import { obtenerMensajeError } from '../services/SesionService'
import { esEstudianteParticipante, puede } from '../config/permisos'

export default function LoginComponente({ onLogin }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [enviando, setEnviando] = useState(false)
  const navegar = useNavigate()
  const ubicacion = useLocation()

  function ingresar(event) {
    event.preventDefault()
    if (enviando) return
    setEnviando(true)
    setError('')
    iniciarSesion({ username, password })
      .then((response) => {
        setPassword('')
        onLogin(response.data)
        const destino = ubicacion.state?.desde
        const inicio = esEstudianteParticipante(response.data) && puede(response.data, 'verInscripciones') ? '/inscripciones' : '/'
        navegar(destino?.startsWith('/') && !destino.startsWith('//') && !destino.startsWith('/login') ? destino : inicio, { replace: true })
      })
      .catch((requestError) => setError(obtenerMensajeError(requestError, 'Credenciales incorrectas.')))
      .finally(() => { setPassword(''); setEnviando(false) })
  }

  return (
    <main className='login-page'>
      <section className='login-card card' aria-labelledby='login-title'>
        <div className='card-body p-4 p-md-5'>
          <div className='login-brand mb-4'><span>EI</span></div>
          <p className='ei-eyebrow mb-2'>Acceso a tu cuenta</p>
          <h1 id='login-title' className='h2 mb-2'>EventoITCH</h1>
          <p className='text-secondary mb-4'>Ingresa para consultar tu perfil y acceder a las secciones de tu cuenta.</p>
          {error && <div className='alert alert-danger' role='alert'>{error}</div>}
          <form onSubmit={ingresar}>
            <label className='form-label' htmlFor='username'>Usuario</label>
            <input id='username' autoComplete='username' maxLength='100' className='form-control mb-3' value={username} onChange={(event) => setUsername(event.target.value)} required />
            <label className='form-label' htmlFor='password'>Contraseña</label>
            <input id='password' type='password' autoComplete='current-password' className='form-control mb-4' value={password} onChange={(event) => setPassword(event.target.value)} minLength='8' maxLength='72' required />
            <button className='btn btn-primary w-100' type='submit' disabled={enviando}>{enviando ? 'Ingresando…' : 'Iniciar sesión'}</button>
          </form>
          <div className='d-flex justify-content-between align-items-center flex-wrap gap-2 mt-3'>
            <Link to='/registro'>Crear cuenta</Link>
            <Link to='/'>Volver al inicio</Link>
          </div>
        </div>
      </section>
    </main>
  )
}
