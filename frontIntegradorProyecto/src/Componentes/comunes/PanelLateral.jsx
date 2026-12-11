import { useEffect, useId, useRef } from 'react';

// El diálogo nativo aporta foco atrapado, Escape y restauración del foco.
// Se presenta como un offcanvas de Bootstrap, sin interferir con sus formularios.
export default function Drawer({
  open,
  onClose,
  title,
  subtitle,
  children,
  footer,
  wide = false
}) {
  const ref = useRef(null),
    label = useId();
  useEffect(() => {
    const panel = ref.current;
    if (open && !panel.open) panel.showModal();
    if (!open && panel.open) panel.close();
    if (open) {
      const previous = document.body.style.overflow;
      document.body.style.overflow = 'hidden';
      return () => {
        document.body.style.overflow = previous;
      };
    }
  }, [open]);
  return <dialog ref={ref} className={`ei-drawer ${wide ? 'ei-drawer-wide' : ''}`} aria-labelledby={label} onCancel={e => {
    e.preventDefault();
    onClose();
  }} onClick={e => {
    if (e.target !== e.currentTarget) return;
    const box = e.currentTarget.getBoundingClientRect();
    if (e.clientX < box.left || e.clientX > box.right || e.clientY < box.top || e.clientY > box.bottom) onClose();
  }}><div className="ei-drawer-layout"><header className="ei-drawer-header"><div><h2 className="h4 mb-1" id={label}>{title}</h2>{subtitle && <div className="text-body-secondary">{subtitle}</div>}</div><button className="btn-close" type="button" aria-label="Cerrar panel" onClick={onClose} /></header><div className="ei-drawer-body">{open ? children : null}</div>{footer && <footer className="ei-drawer-footer">{footer}</footer>}</div></dialog>;
}
