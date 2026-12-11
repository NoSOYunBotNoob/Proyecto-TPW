import { useId } from 'react';
export default function CamposFormulario({
  campos,
  valor,
  onChange
}) {
  const prefijo = useId();
  return <div className='row g-3'>{campos.map(c => {
      const id = prefijo + c.nombre,
        value = valor[c.nombre] ?? '';
      const cambiar = value => onChange({
        ...valor,
        [c.nombre]: value
      });
      return <div className={c.ancho || 'col-md-6'} key={c.nombre}><label className='form-label' htmlFor={id}>{c.etiqueta}{c.requerido !== false && ' *'}</label>
      {c.tipo === 'select' ? <select id={id} className='form-select' required={c.requerido !== false} disabled={c.deshabilitado} value={value} onChange={e => cambiar(e.target.value)}><option value=''>Seleccionar</option>{(c.opciones || []).map(o => <option key={o.valor} value={o.valor}>{o.texto}</option>)}</select> : c.tipo === 'textarea' ? <textarea id={id} className='form-control' required={c.requerido !== false} maxLength={c.maxLength} value={value} onChange={e => cambiar(e.target.value)} /> : c.tipo === 'checkbox' ? <input id={id} className='form-check-input d-block' type='checkbox' checked={Boolean(value)} disabled={c.deshabilitado} onChange={e => cambiar(e.target.checked)} /> : <input id={id} className='form-control' type={c.tipo || 'text'} required={c.requerido !== false} readOnly={c.soloLectura} disabled={c.deshabilitado} value={value} min={c.min} max={c.max} step={c.step} pattern={c.pattern} maxLength={c.maxLength} onChange={e => cambiar(e.target.value)} />}
      {c.ayuda && <p className='form-text'>{c.ayuda}</p>}
    </div>;
    })}</div>;
}
