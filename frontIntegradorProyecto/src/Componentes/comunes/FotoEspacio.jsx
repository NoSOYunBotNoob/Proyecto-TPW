import { useEffect, useState } from 'react';
import { getFotoEspacio } from '../../services/EspacioService';

const SVG_SIN_FOTO = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 160 112">
  <rect width="160" height="112" rx="10" fill="#edf4ef"/>
  <rect x="44" y="18" width="72" height="50" rx="7" fill="#ffffff" stroke="#a9c2b5" stroke-width="2.5"/>
  <circle cx="64" cy="34" r="5" fill="#8aa899"/>
  <path d="M51 62l19-18 14 13 11-9 14 14H51z" fill="#b8cbc0"/>
  <line x1="42" y1="70" x2="118" y2="16" stroke="#5b7066" stroke-width="3" stroke-linecap="round"/>
  <text x="80" y="92" text-anchor="middle" font-family="system-ui,-apple-system,sans-serif" font-size="13" font-weight="700" fill="#466055" letter-spacing="0.4">SIN IMAGEN</text>
</svg>`;

export const IMAGEN_SIN_FOTO = `data:image/svg+xml;utf8,${encodeURIComponent(SVG_SIN_FOTO)}`;

/** Miniatura de la fotografía de un espacio o marcador visual cuando no tiene imagen. */
export function MiniaturaEspacio({ espacio, version = 0, onClick }) {
  const clave = espacio?.fotoLugar ? `${espacio.id}|${espacio.fotoLugar}|${version}` : '';
  const [estado, setEstado] = useState({ clave: '', url: '' });

  useEffect(() => {
    if (!clave) return undefined;
    let activo = true;
    let objetoUrl = '';
    getFotoEspacio(espacio.id)
      .then(({ data }) => {
        if (!activo) return;
        objetoUrl = URL.createObjectURL(data);
        setEstado({ clave, url: objetoUrl });
      })
      .catch(() => {
        if (activo) setEstado({ clave, url: '' });
      });
    return () => {
      activo = false;
      if (objetoUrl) URL.revokeObjectURL(objetoUrl);
    };
  }, [clave, espacio.id]);

  const url = estado.clave === clave ? estado.url : '';
  const sinImagen = !url;
  const nombre = espacio?.nombre || 'espacio';
  const contenido = (
    <img
      src={url || IMAGEN_SIN_FOTO}
      alt={sinImagen ? `${nombre} sin fotografía` : `Fotografía de ${nombre}`}
      className={sinImagen ? 'ei-space-thumb-img is-empty' : 'ei-space-thumb-img'}
      loading='lazy'
    />
  );

  if (!onClick) return contenido;
  return (
    <button
      type='button'
      className='ei-space-thumb-btn'
      onClick={onClick}
      title={sinImagen ? 'Sin imagen · Clic para agregar fotografía' : 'Ver o actualizar fotografía'}
    >
      {contenido}
    </button>
  );
}

/** Vista previa ampliada dentro del panel de detalle o registro de un espacio. */
export function PreviewFotoEspacio({ nombre, urlLocal, urlRemota, cargando }) {
  const src = urlLocal || urlRemota || IMAGEN_SIN_FOTO;
  const sinImagen = !urlLocal && !urlRemota;
  const etiqueta = urlLocal
    ? 'Vista previa lista para guardar'
    : sinImagen
      ? 'Este espacio aún no tiene fotografía registrada'
      : '';

  return (
    <figure className='ei-space-preview mb-3'>
      {cargando ? (
        <div className='ei-space-preview-loading' role='status'>Cargando fotografía…</div>
      ) : (
        <img
          src={src}
          alt={sinImagen ? `${nombre || 'Espacio'} sin fotografía` : `Fotografía de ${nombre || 'espacio'}`}
          className={sinImagen ? 'ei-space-preview-img is-empty' : 'ei-space-preview-img'}
        />
      )}
      {etiqueta && !cargando && (
        <figcaption className='ei-space-preview-caption'>{etiqueta}</figcaption>
      )}
    </figure>
  );
}
