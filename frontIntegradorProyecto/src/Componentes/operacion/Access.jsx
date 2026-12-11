import { AccessContext as Context } from './accessContext';
import { obtenerIdentidad, tieneRol } from '../../services/SesionService';
import { useEventos } from '../comunes/EventosStore';
import { useMemo } from 'react';
export function AccessProvider({
  children
}) {
  const identidad = obtenerIdentidad(),
    {
      gestiona
    } = useEventos();
  const admin = tieneRol('ROLE_ADMINISTRADOR'),
    organizer = tieneRol('ROLE_ORGANIZADOR'),
    student = tieneRol('ROLE_ESTUDIANTE') && !admin;
  const staff = admin || organizer;
  const solicitaParticipacion = Boolean(identidad.aprobada) && tieneRol('ROLE_DOCENTE', 'ROLE_GENERAL_INVITADO') && !staff;
  const canParticipate = student || solicitaParticipacion;
  const usuarioId = identidad.usuarioId;
  const docente = tieneRol('ROLE_DOCENTE');
  const value = useMemo(() => ({
    admin,
    staff,
    student,
    solicitaParticipacion,
    canParticipate,
    organizer,
    canManageEvent: gestiona,
    ownStudentId: canParticipate ? String(usuarioId) : '',
    canEnroll: canParticipate,
    canScan: admin || canParticipate,
    label: admin ? 'Administrador' : organizer ? 'Organizador' : student ? 'Estudiante' : solicitaParticipacion ? (docente ? 'Docente' : 'Invitado') : 'Consulta'
  }), [admin, staff, student, solicitaParticipacion, canParticipate, organizer, gestiona, usuarioId, docente]);
  return <Context.Provider value={value}>{children}</Context.Provider>;
}
