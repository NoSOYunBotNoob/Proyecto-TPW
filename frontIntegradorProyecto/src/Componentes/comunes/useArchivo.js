import { useEffect, useRef, useState } from 'react'
import { obtenerMensajeError } from '../../services/SesionService'

// No crear URLs de respuestas que llegaron después de cerrar o cambiar de vista.
export default function useArchivo() {
  const actual = useRef(''), secuencia = useRef(0), activo = useRef(true)
  const [url, setUrl] = useState(''), [error, setError] = useState('')
  useEffect(() => {
    activo.current = true
    const invalidar = () => { secuencia.current += 1 }
    const liberar = () => { if (actual.current) URL.revokeObjectURL(actual.current); actual.current = '' }
    return () => { activo.current = false; invalidar(); liberar() }
  }, [])
  function cerrar() {
    secuencia.current += 1
    if (actual.current) URL.revokeObjectURL(actual.current)
    actual.current = ''; setUrl(''); setError('')
  }
  async function abrir(cargar) {
    const turno = ++secuencia.current
    setError('')
    if (actual.current) URL.revokeObjectURL(actual.current)
    actual.current = ''; setUrl('')
    try {
      const blob = await cargar()
      if (!activo.current || turno !== secuencia.current) return false
      if (actual.current) URL.revokeObjectURL(actual.current)
      actual.current = URL.createObjectURL(blob); setUrl(actual.current)
      return true
    } catch (error) {
      const data = error?.response?.data
      if (data instanceof Blob && (!data.type || data.type.includes('json') || data.type.startsWith('text/'))) {
        try {
          const texto = await data.text()
          try {
            error.response.data = JSON.parse(texto)
          } catch {
            error.response.data = texto
          }
        } catch { /* Conservar el error original si el blob no puede leerse. */ }
      }
      if (activo.current && turno === secuencia.current) setError(obtenerMensajeError(error))
      return false
    }
  }
  return { url, error, abrir, cerrar }
}
