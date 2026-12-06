import { Component, computed, inject } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { NAV_ITEMS } from '../../../layout/nav-items';
import { etiqueta } from '../../utils/etiquetas';

/** Inicio: accesos directos a las opciones del rol. */
@Component({
  selector: 'app-home',
  imports: [MatCardModule, MatIconModule, RouterLink],
  template: `
    <h1>Bienvenido(a), {{ auth.user()?.nombreCompleto }}</h1>
    <p class="muted">Ingresaste como <strong>{{ rol() }}</strong>. Estas son tus opciones:</p>
    <div class="cards">
      @for (item of accesos(); track item.route) {
        <a [routerLink]="item.route" class="acceso">
          <mat-card appearance="outlined">
            <mat-card-content>
              <mat-icon>{{ item.icon }}</mat-icon>
              <span>{{ item.label }}</span>
            </mat-card-content>
          </mat-card>
        </a>
      }
    </div>
  `,
  styles: `
    .acceso { text-decoration: none; color: inherit; }
    mat-card-content { display: flex; align-items: center; gap: 12px; font: var(--mat-sys-title-medium); }
    mat-icon { color: var(--mat-sys-primary); }
    mat-card:hover { background: var(--mat-sys-surface-container); }
  `,
})
export class Home {
  protected readonly auth = inject(AuthService);
  protected readonly rol = computed(() => etiqueta(this.auth.rol()));
  protected readonly accesos = computed(() => {
    const rol = this.auth.rol();
    return NAV_ITEMS.filter((i) => i.route !== '/inicio' && rol !== null && i.roles.includes(rol));
  });
}
