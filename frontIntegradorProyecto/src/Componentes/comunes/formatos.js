export const lista = data => Array.isArray(data) ? data : Array.isArray(data?.content) ? data.content : [];
export const fecha = value => !value ? '—' : /^\d{4}-\d{2}-\d{2}$/.test(value) ? value.split('-').reverse().join('/') : /[Zz]$|[+-]\d{2}:\d{2}(?:\[.*\])?$/.test(value) ? new Date(value).toLocaleString('es-MX', {
  timeZone: 'America/Mexico_City'
}) : value.replace('T', ' ').slice(0, 19);
export const campo = (nombre, etiqueta, tipo = 'text', extra = {}) => ({
  nombre,
  etiqueta,
  tipo,
  ...extra
});
export const opciones = rows => rows.map(row => ({
  valor: row.id ?? row.usuarioId,
  texto: row.titulo || row.nombre || [row.nombre, row.apellidos].filter(Boolean).join(' ')
}));
export const entero = value => Number(value);
