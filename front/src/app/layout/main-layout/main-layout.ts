import { Component, computed, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatToolbarModule } from '@angular/material/toolbar';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Rol } from '../../core/models/auth.model';
import { AuthService } from '../../core/services/auth.service';

interface NavItem {
  label: string;
  icon: string;
  route: string;
  roles: Rol[];
}

/** Navegación lateral por rol (alumno, tutor, coordinador). Las rutas se irán habilitando por sprint. */
const NAV_ITEMS: NavItem[] = [
  { label: 'Inicio', icon: 'home', route: '/inicio', roles: ['ALUMNO', 'TUTOR', 'COORDINADOR'] },
  // M1 - IAM y gestión académica
  { label: 'Usuarios', icon: 'group', route: '/usuarios', roles: ['COORDINADOR'] },
  { label: 'Cursos', icon: 'menu_book', route: '/cursos', roles: ['COORDINADOR'] },
  // M2 - Disponibilidad y reservas
  { label: 'Mi disponibilidad', icon: 'event_available', route: '/disponibilidad', roles: ['TUTOR'] },
  { label: 'Buscar tutor', icon: 'search', route: '/tutores', roles: ['ALUMNO'] },
  { label: 'Mis reservas', icon: 'event_note', route: '/reservas', roles: ['ALUMNO'] },
  // M3 - Ejecución de sesiones
  { label: 'Mi agenda', icon: 'calendar_month', route: '/agenda', roles: ['TUTOR'] },
  // M4 - Seguimiento y reportes
  { label: 'Alumnos en riesgo', icon: 'warning', route: '/alertas', roles: ['TUTOR', 'COORDINADOR'] },
  { label: 'Dashboard', icon: 'insights', route: '/dashboard', roles: ['COORDINADOR'] },
];

@Component({
  selector: 'app-main-layout',
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatToolbarModule,
    MatSidenavModule,
    MatListModule,
    MatIconModule,
    MatButtonModule,
  ],
  templateUrl: './main-layout.html',
  styleUrl: './main-layout.scss',
})
export class MainLayout {
  protected readonly auth = inject(AuthService);

  protected readonly navItems = computed(() => {
    const rol = this.auth.rol();
    return NAV_ITEMS.filter((item) => rol !== null && item.roles.includes(rol));
  });
}
