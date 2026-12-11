import { useEffect, useRef, useState } from 'react';
import { Fields } from './Forms';
import { field } from './schemas';
import { useAccess } from './accessContext';
import { Link } from 'react-router-dom';
import { fecha } from '../comunes/formatos';
export default function QrScan({
  api,
  cameraOnly = false,
  onRegistrada,
  regreso = '/asistencia'
}) {
  const {
    ownStudentId
  } = useAccess();
  const [value, setValue] = useState(() => ({
      estudianteId: ownStudentId
    })),
    [file, setFile] = useState(null),
    [busy, setBusy] = useState(false),
    [result, setResult] = useState(null),
    [error, setError] = useState('');
  const [camera, setCamera] = useState(false),
    [opening, setOpening] = useState(false),
    [ready, setReady] = useState(false);
  const video = useRef(null),
    stream = useRef(null),
    generation = useRef(0),
    mounted = useRef(true),
    sending = useRef(false);
  function stop() {
    generation.current++;
    stream.current?.getTracks().forEach(t => t.stop());
    stream.current = null;
    if (video.current) video.current.srcObject = null;
    setCamera(false);
    setReady(false);
    setOpening(false);
  }
  useEffect(() => {
    mounted.current = true;
    const invalidate = () => {
      generation.current++;
    };
    return () => {
      mounted.current = false;
      invalidate();
      stream.current?.getTracks().forEach(t => t.stop());
      stream.current = null;
    };
  }, []);
  async function start() {
    setError('');
    setResult(null);
    if (!window.isSecureContext || !navigator.mediaDevices?.getUserMedia) {
      setError(cameraOnly ? 'Tu navegador no permite usar la cámara en esta conexión. Accede mediante una conexión segura o solicita ayuda a la organización.' : 'Tu navegador no permite usar la cámara en esta conexión. Puedes seleccionar una imagen del código.');
      return;
    }
    const seq = ++generation.current;
    setOpening(true);
    try {
      const media = await navigator.mediaDevices.getUserMedia({
        video: {
          facingMode: {
            ideal: 'environment'
          },
          width: {
            ideal: 1280
          }
        },
        audio: false
      });
      if (!mounted.current || seq !== generation.current) {
        media.getTracks().forEach(t => t.stop());
        return;
      }
      stream.current = media;
      setCamera(true);
    } catch (e) {
      if (mounted.current && seq === generation.current) setError(e.name === 'NotAllowedError' ? 'Permite el acceso a la cámara en tu navegador.' : e.name === 'NotFoundError' ? (cameraOnly ? 'No se encontró una cámara disponible.' : 'No se encontró una cámara. Puedes subir una imagen del QR.') : 'No se pudo abrir la cámara. Comprueba que otra aplicación no la esté usando.');
    } finally {
      if (mounted.current && seq === generation.current) setOpening(false);
    }
  }
  useEffect(() => {
    if (camera && video.current) {
      video.current.srcObject = stream.current;
      video.current.play().catch(() => setError('No se pudo iniciar el video. Vuelve a abrir la cámara.'));
    }
  }, [camera]);
  async function send(image) {
    const student = ownStudentId || value.estudianteId;
    if (!student) throw Error('Selecciona el estudiante antes de registrar la asistencia.');
    if (!image) throw Error('Selecciona una imagen del código QR.');
    const body = new FormData();
    body.append('imagen', image, 'codigo-qr.png');
    body.append('estudianteId', student);
    const data = await api('/api/qr/escanear', {
      method: 'POST',
      body
    });
    if (mounted.current) {
      setResult(data);
      stop();
      onRegistrada?.(data);
    }
  }
  async function run(capture) {
    if (sending.current) return;
    sending.current = true;
    setBusy(true);
    setError('');
    setResult(null);
    try {
      if (cameraOnly && !capture) throw Error('Utiliza la cámara para registrar tu asistencia.');
      let image = file;
      if (capture) {
        if (!video.current?.videoWidth) throw Error('Espera a que la cámara muestre la imagen.');
        const canvas = document.createElement('canvas');
        canvas.width = video.current.videoWidth;
        canvas.height = video.current.videoHeight;
        canvas.getContext('2d').drawImage(video.current, 0, 0);
        image = await new Promise(resolve => canvas.toBlob(resolve, 'image/png'));
      }
      await send(image);
    } catch (e) {
      if (mounted.current) setError(e.message);
    } finally {
      sending.current = false;
      if (mounted.current) setBusy(false);
    }
  }
  return <section className="card"><div className="card-body"><h3 className="h5">Escanear código QR</h3><p className="text-body-secondary">Apunta la cámara al código de la sesión y pulsa «Capturar y registrar asistencia»{cameraOnly ? '.' : ', o selecciona una imagen.'}</p>
  {!ownStudentId && <div className="row g-3 mb-3"><Fields fields={[{
          ...field('estudianteId', 'Estudiante', 'number'),
          own: true
        }]} value={value} onChange={setValue} /></div>}
  <div className="ei-actions mb-3"><button type="button" className="btn btn-outline-primary" disabled={busy || opening || camera} onClick={start}>{opening ? 'Abriendo cámara…' : 'Abrir cámara'}</button>{(camera || opening) && <button type="button" className="btn btn-outline-secondary" disabled={busy} onClick={stop}>Cerrar cámara</button>}</div>
  {camera && <div className="ei-camera-panel mb-4"><video ref={video} autoPlay playsInline muted aria-label="Vista de la cámara para escanear QR" onLoadedData={() => setReady(true)} /><p className="form-text">Procura que el QR completo esté enfocado y bien iluminado.</p><button type="button" className="btn btn-primary" disabled={busy || !ready || !(ownStudentId || value.estudianteId)} onClick={() => run(true)}>{busy ? 'Validando…' : 'Capturar y registrar asistencia'}</button></div>}
  {!cameraOnly && <form onSubmit={e => {
        e.preventDefault();
        run(false);
      }}><label className="form-label" htmlFor="scan-image">Imagen del código QR</label><input id="scan-image" className="form-control" type="file" accept="image/*" required disabled={busy} onChange={e => setFile(e.target.files[0])} /><button className="btn btn-primary mt-3" disabled={busy || !file || !(ownStudentId || value.estudianteId)}>{busy ? 'Procesando…' : 'Escanear imagen y registrar asistencia'}</button></form>}
  {error && <div className="alert alert-danger mt-3" role="alert">{error}</div>}{result && <section className={'alert mt-3 ' + (result.asistio ? 'alert-success' : 'alert-info')} role='status'><h4 className='h6'>{result.asistio ? result.registradaAhora ? 'Asistencia registrada' : 'Tu asistencia ya estaba registrada' : 'Revisa el estado de tu asistencia'}</h4><p className='mb-2'>{fecha(result.fechaHoraEntrada || result.fechaEvento)}</p>{!onRegistrada && <Link to={regreso}>Ver mi asistencia</Link>}</section>}
 </div></section>;
}
