import { Component, computed, inject } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { NAV_ITEMS } from '../../../layout/nav-items';
import { etiqueta } from '../../utils/etiquetas';

/** Inicio: saludo y accesos directos a las opciones del rol. */
@Component({
  selector: 'app-home',
  imports: [MatIconModule, RouterLink],
  template: `
    <p class="eyebrow">{{ rol() }}</p>
    <h1 class="hello">Hola, {{ nombre() }}.</h1>
    <p class="muted lead">¿Qué quieres hacer hoy?</p>
    <div class="tiles">
      @for (item of accesos(); track item.route) {
        <a [routerLink]="item.route" class="tile">
          <span class="icon"><mat-icon class="filled">{{ item.icon }}</mat-icon></span>
          <span class="label">{{ item.label }}</span>
          <mat-icon class="chevron">chevron_right</mat-icon>
        </a>
      }
    </div>
  `,
  styles: `
    .eyebrow { margin: 8px 0 4px; font-size: 13px; font-weight: 600; color: var(--g-blue); text-transform: uppercase; letter-spacing: .06em; }
    .hello { margin: 0; font-size: 40px; font-weight: 600; }
    .lead { margin: 6px 0 28px; font-size: 17px; }
    .tiles { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 14px; }
    .tile { display: flex; align-items: center; gap: 14px; padding: 18px; background: #fff; border-radius: 18px;
      box-shadow: var(--app-shadow); color: inherit; text-decoration: none; transition: transform .15s ease, box-shadow .15s ease; }
    .tile:hover { transform: translateY(-2px); box-shadow: 0 8px 24px rgba(0,0,0,.08); }
    .icon { display: grid; place-items: center; width: 44px; height: 44px; border-radius: 12px; }
    .label { flex: 1; font-size: 16px; font-weight: 500; }
    .chevron { color: #c7c7cc; }
    .tile:nth-child(4n + 1) .icon { background: var(--g-blue-soft); color: var(--g-blue); }
    .tile:nth-child(4n + 2) .icon { background: var(--g-red-soft); color: var(--g-red); }
    .tile:nth-child(4n + 3) .icon { background: var(--g-yellow-soft); color: #e37400; }
    .tile:nth-child(4n + 4) .icon { background: var(--g-green-soft); color: var(--g-green); }
  `,
})
export class Home {
  protected readonly auth = inject(AuthService);
  protected readonly rol = computed(() => etiqueta(this.auth.rol()));
  protected readonly nombre = computed(() => this.auth.user()?.nombreCompleto.split(' ')[0] ?? '');
  protected readonly accesos = computed(() => {
    const rol = this.auth.rol();
    return NAV_ITEMS.filter((i) => i.route !== '/inicio' && rol !== null && i.roles.includes(rol));
  });
}
