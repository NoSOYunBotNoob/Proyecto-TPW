import Panel from './PanelLateral';
export default function Confirmacion({
  abierto,
  titulo,
  mensaje,
  ocupado,
  error,
  onCerrar,
  onConfirmar
}) {
  return <Panel open={abierto} title={titulo} onClose={() => {
    if (!ocupado) onCerrar();
  }} footer={<div className='ei-actions justify-content-end'><button className='btn btn-outline-secondary' disabled={ocupado} onClick={onCerrar}>Conservar</button><button className='btn btn-danger' disabled={ocupado} onClick={onConfirmar}>{ocupado ? 'Procesando…' : 'Confirmar'}</button></div>}>
    <p>{mensaje}</p>{error && <p className='alert alert-danger' role='alert'>{error}</p>}
  </Panel>;
}
