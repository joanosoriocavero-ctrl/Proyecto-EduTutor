import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/guards/auth.guard';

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
      // Rutas de cada módulo (usar canActivate: [roleGuard] y data: { roles: [...] })
      { path: '**', loadComponent: () => import('./shared/pages/not-found/not-found').then((m) => m.NotFound) },
    ],
  },
];
