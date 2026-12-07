import { Component, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { Evaluacion, Reserva } from '../../core/models/api.model';
import { FechaPipe } from '../../shared/components/pipes';
import { EvaluacionesService } from '../services/evaluaciones.service';

/** HU16 - Calificar de 1 a 5 estrellas una sesión realizada. */
@Component({
  selector: 'app-evaluar-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatIconModule, MatFormFieldModule, MatInputModule, FechaPipe],
  template: `
    <h2 mat-dialog-title>Evaluar sesión</h2>
    <mat-dialog-content class="dialog-form">
      <p>
        {{ reserva.curso.nombre }} con {{ reserva.tutor.nombreCompleto }}<br />
        <span class="muted">{{ reserva.fecha | fecha }}, {{ reserva.horaInicio }} – {{ reserva.horaFin }}</span>
      </p>
      <div class="stars" role="radiogroup" aria-label="Puntuación">
        @for (n of [1, 2, 3, 4, 5]; track n) {
          <button mat-icon-button type="button" role="radio" [attr.aria-checked]="puntuacion() === n"
                  [attr.aria-label]="n + ' estrellas'" (click)="puntuacion.set(n)">
            <mat-icon [class.filled]="n <= puntuacion()">star</mat-icon>
          </button>
        }
      </div>
      <mat-form-field appearance="outline">
        <mat-label>Comentario (opcional)</mat-label>
        <textarea matInput rows="3" [formControl]="comentario" maxlength="500"></textarea>
      </mat-form-field>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close>Cancelar</button>
      <button mat-flat-button (click)="enviar()" [disabled]="puntuacion() === 0 || saving()">Enviar</button>
    </mat-dialog-actions>
  `,
  styles: `.stars { display: flex; color: var(--g-yellow); margin-bottom: 12px; justify-content: center; }`,
})
export class EvaluarDialog {
  private readonly service = inject(EvaluacionesService);
  private readonly ref = inject(MatDialogRef<EvaluarDialog, Evaluacion | null>);
  protected readonly reserva = inject<Reserva>(MAT_DIALOG_DATA);
  protected readonly puntuacion = signal(0);
  protected readonly saving = signal(false);
  protected readonly comentario = new FormControl('', { nonNullable: true, validators: Validators.maxLength(500) });

  protected enviar(): void {
    this.saving.set(true);
    this.service
      .evaluar(this.reserva.id, { puntuacion: this.puntuacion(), comentario: this.comentario.value.trim() || null })
      .subscribe({
        next: (e) => this.ref.close(e),
        // 409 ya evaluada / 422 fuera de plazo: el interceptor muestra el motivo
        error: () => this.ref.close(null),
      });
  }
}
