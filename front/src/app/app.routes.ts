import { Routes } from '@angular/router';
import { authGuard, guestGuard, roleGuard } from './core/guards/auth.guard';
import { Rol } from './core/models/auth.model';

const soloRoles = (...roles: Rol[]) => ({ canActivate: [roleGuard], data: { roles } });

export const routes: Routes = [
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () => import('./iam/pages/login/login').then((m) => m.Login),
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./layout/main-layout/main-layout').then((m) => m.MainLayout),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'inicio' },
      { path: 'inicio', loadComponent: () => import('./shared/pages/home/home').then((m) => m.Home) },
      // M1 - IAM y gestión académica (HU02, HU03, HU04)
      {
        path: 'usuarios',
        ...soloRoles('COORDINADOR'),
        loadComponent: () => import('./iam/pages/usuarios/usuarios').then((m) => m.Usuarios),
      },
      {
        path: 'cursos',
        ...soloRoles('COORDINADOR'),
        loadComponent: () => import('./academic/pages/cursos/cursos').then((m) => m.Cursos),
      },
      // M2 - Disponibilidad y reservas (HU05-HU08)
      {
        path: 'disponibilidad',
        ...soloRoles('TUTOR'),
        loadComponent: () => import('./scheduling/pages/disponibilidad/disponibilidad').then((m) => m.DisponibilidadPage),
      },
      {
        path: 'tutores',
        ...soloRoles('ALUMNO'),
        loadComponent: () => import('./scheduling/pages/buscar-tutor/buscar-tutor').then((m) => m.BuscarTutor),
      },
      {
        path: 'reservas',
        ...soloRoles('ALUMNO'),
        loadComponent: () => import('./scheduling/pages/mis-reservas/mis-reservas').then((m) => m.MisReservas),
      },
      // M3 - Ejecución de sesiones (HU09-HU12)
      {
        path: 'agenda',
        ...soloRoles('TUTOR'),
        loadComponent: () => import('./sessions/pages/agenda/agenda').then((m) => m.Agenda),
      },
      {
        path: 'historial',
        ...soloRoles('ALUMNO'),
        loadComponent: () => import('./sessions/pages/historial/historial').then((m) => m.HistorialPage),
      },
      {
        path: 'historial/:alumnoId',
        ...soloRoles('TUTOR', 'COORDINADOR'),
        loadComponent: () => import('./sessions/pages/historial/historial').then((m) => m.HistorialPage),
      },
      // M4 - Seguimiento y reportes (HU13-HU16)
      {
        path: 'alertas',
        ...soloRoles('TUTOR', 'COORDINADOR'),
        loadComponent: () => import('./tracking/pages/alertas/alertas').then((m) => m.Alertas),
      },
      {
        path: 'dashboard',
        ...soloRoles('COORDINADOR'),
        loadComponent: () => import('./tracking/pages/dashboard/dashboard').then((m) => m.DashboardPage),
      },
      { path: '**', loadComponent: () => import('./shared/pages/not-found/not-found').then((m) => m.NotFound) },
    ],
  },
];
