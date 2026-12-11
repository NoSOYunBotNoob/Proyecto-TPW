export default function EstadoVista({
  titulo = 'Cargando…',
  mensaje,
  error = false,
  onReintentar
}) {
  return <section className={error ? 'card ei-empty border-danger' : 'card ei-empty'} role={error ? 'alert' : 'status'}>
    {!error && <span className='spinner-border spinner-border-sm mx-auto mb-3' aria-hidden='true' />}
    <h1 className='h4'>{titulo}</h1>{mensaje && <p>{mensaje}</p>}
    {onReintentar && <button className='btn btn-primary align-self-center' onClick={onReintentar}>Reintentar</button>}
  </section>;
}
