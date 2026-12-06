import { Rol } from '../core/models/auth.model';

export interface NavItem {
  label: string;
  icon: string;
  route: string;
  roles: Rol[];
}

/** Navegación lateral por rol (alumno, tutor, coordinador). */
export const NAV_ITEMS: NavItem[] = [
  { label: 'Inicio', icon: 'home', route: '/inicio', roles: ['ALUMNO', 'TUTOR', 'COORDINADOR'] },
  // M1 - IAM y gestión académica
  { label: 'Usuarios', icon: 'group', route: '/usuarios', roles: ['COORDINADOR'] },
  { label: 'Cursos', icon: 'menu_book', route: '/cursos', roles: ['COORDINADOR'] },
  // M2 - Disponibilidad y reservas
  { label: 'Mi disponibilidad', icon: 'event_available', route: '/disponibilidad', roles: ['TUTOR'] },
  { label: 'Buscar tutor', icon: 'search', route: '/tutores', roles: ['ALUMNO'] },
  { label: 'Mis reservas', icon: 'event_note', route: '/reservas', roles: ['ALUMNO'] },
  { label: 'Mi historial', icon: 'history', route: '/historial', roles: ['ALUMNO'] },
  // M3 - Ejecución de sesiones
  { label: 'Mi agenda', icon: 'calendar_month', route: '/agenda', roles: ['TUTOR'] },
  // M4 - Seguimiento y reportes
  { label: 'Alumnos en riesgo', icon: 'warning', route: '/alertas', roles: ['TUTOR', 'COORDINADOR'] },
  { label: 'Dashboard', icon: 'insights', route: '/dashboard', roles: ['COORDINADOR'] },
];
