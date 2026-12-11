export default function CabeceraPagina({
  seccion,
  titulo,
  descripcion,
  children
}) {
  return <header className='ei-hero'>
    <div>{seccion && <p className='ei-eyebrow mb-2'>{seccion}</p>}<h1>{titulo}</h1>
      {descripcion && <p className='text-body-secondary mb-0'>{descripcion}</p>}</div>
    {children && <div className='ei-actions'>{children}</div>}
  </header>;
}
