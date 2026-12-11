import { useState } from 'react';
export default function TablaDatos({
  filas = [],
  columnas,
  acciones,
  vacio = 'No hay registros para esta consulta.'
}) {
  const [pagina, setPagina] = useState(0);
  const paginas = Math.max(1, Math.ceil(filas.length / 15)),
    actual = Math.min(pagina, paginas - 1);
  return <section className='card ei-records'>
    {!filas.length ? <p className='ei-empty mb-0'>{vacio}</p> : <><div className='table-responsive'><table className='table table-hover mb-0'><thead><tr>{columnas.map(c => <th key={c.clave} scope='col'>{c.titulo}</th>)}{acciones && <th scope='col'>Acciones</th>}</tr></thead><tbody>
      {filas.slice(actual * 15, (actual + 1) * 15).map((fila, i) => <tr key={fila.id ?? fila.usuarioId ?? i}>{columnas.map(c => <td key={c.clave}>{c.render ? c.render(fila) : String(fila[c.clave] ?? '—')}</td>)}{acciones && <td><div className='ei-actions'>{acciones(fila)}</div></td>}</tr>)}
    </tbody></table></div><footer className='card-footer ei-pagination'><span>{filas.length} registros · página {actual + 1} de {paginas}</span><div className='ei-actions'><button className='btn btn-sm btn-outline-secondary' disabled={!actual} onClick={() => setPagina(actual - 1)}>Anterior</button><button className='btn btn-sm btn-outline-secondary' disabled={actual >= paginas - 1} onClick={() => setPagina(actual + 1)}>Siguiente</button></div></footer></>}
  </section>;
}
