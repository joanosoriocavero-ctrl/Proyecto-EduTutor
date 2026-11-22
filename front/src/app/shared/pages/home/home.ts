import { Component, inject } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { AuthService } from '../../../core/services/auth.service';

@Component({
  selector: 'app-home',
  imports: [MatCardModule],
  template: `
    <h1>Bienvenido(a), {{ auth.user()?.nombreCompleto }}</h1>
    <mat-card appearance="outlined">
      <mat-card-content>
        Ingresaste como <strong>{{ auth.rol() }}</strong>. Usa el menú lateral para acceder a tus opciones.
      </mat-card-content>
    </mat-card>
  `,
})
export class Home {
  protected readonly auth = inject(AuthService);
}
