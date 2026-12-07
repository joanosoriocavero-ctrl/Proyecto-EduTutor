import { Component, computed, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { MatSidenavModule } from '@angular/material/sidenav';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { Logo } from '../../shared/components/logo';
import { etiqueta } from '../../shared/utils/etiquetas';
import { NAV_ITEMS } from '../nav-items';

/** "Ana María Pérez" -> "AP" */
export function iniciales(nombre: string | undefined): string {
  const partes = (nombre ?? '').trim().split(/\s+/).filter(Boolean);
  if (partes.length === 0) return '';
  const ultima = partes.length > 1 ? partes[partes.length - 1][0] : '';
  return (partes[0][0] + ultima).toUpperCase();
}

@Component({
  selector: 'app-main-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, MatSidenavModule, MatListModule, MatIconModule, MatButtonModule, Logo],
  templateUrl: './main-layout.html',
  styleUrl: './main-layout.scss',
})
export class MainLayout {
  protected readonly auth = inject(AuthService);

  protected readonly navItems = computed(() => {
    const rol = this.auth.rol();
    return NAV_ITEMS.filter((item) => rol !== null && item.roles.includes(rol));
  });
  protected readonly iniciales = computed(() => iniciales(this.auth.user()?.nombreCompleto));
  protected readonly rol = computed(() => etiqueta(this.auth.rol()));
}
