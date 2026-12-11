import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import 'bootstrap/dist/css/bootstrap.min.css'
import 'bootstrap-icons/font/bootstrap-icons.css'
import './index.css'
import './styles/eventoitch.css'
// Un fallo del grafo de módulos sucede antes de que un ErrorBoundary pueda actuar.
// Mantener un aviso utilizable en lugar de dejar la pantalla en blanco.
const contenedor = document.getElementById('root')
import('./App.jsx').then(({ default: App }) => {
  createRoot(contenedor).render(<StrictMode><App /></StrictMode>)
}).catch(() => {
  const aviso = document.createElement('section')
  aviso.className = 'container py-5'
  const titulo = document.createElement('h1')
  titulo.textContent = 'No fue posible cargar EventoITCH'
  const mensaje = document.createElement('p')
  mensaje.textContent = 'Recarga la página. Si el problema continúa, contacta a la administración.'
  const boton = document.createElement('button')
  boton.className = 'btn btn-primary'
  boton.textContent = 'Volver a cargar'
  boton.onclick = () => window.location.reload()
  aviso.append(titulo, mensaje, boton)
  contenedor.replaceChildren(aviso)
})
