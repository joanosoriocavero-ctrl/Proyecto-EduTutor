import { Component, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Curso, DisponibilidadLibre, Reserva } from '../../../core/models/api.model';
import { EtiquetaPipe, FechaPipe } from '../../../shared/components/pipes';
import { ReservasService } from '../../services/reservas.service';

export interface ReservarData {
  bloque: DisponibilidadLibre;
  curso: Curso;
}

/** HU07 - Confirmar reserva indicando el tema a reforzar. */
@Component({
  selector: 'app-reservar-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule, EtiquetaPipe, FechaPipe],
  template: `
    <h2 mat-dialog-title>Confirmar reserva</h2>
    <mat-dialog-content class="dialog-form">
      <p>
        <strong>{{ data.curso.nombre }}</strong> con {{ data.bloque.tutor.nombreCompleto }}<br />
        {{ data.bloque.fecha | fecha }}, {{ data.bloque.horaInicio }} – {{ data.bloque.horaFin }} ·
        {{ data.bloque.modalidad | etiqueta }}
      </p>
      <mat-form-field appearance="outline">
        <mat-label>Tema a reforzar</mat-label>
        <textarea matInput rows="3" [formControl]="tema" maxlength="200"></textarea>
        <mat-hint align="end">{{ tema.value.length }}/200</mat-hint>
        <mat-error>Entre 3 y 200 caracteres</mat-error>
      </mat-form-field>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close>Cancelar</button>
      <button mat-flat-button (click)="confirmar()" [disabled]="saving()">Reservar</button>
    </mat-dialog-actions>
  `,
})
export class ReservarDialog {
  private readonly service = inject(ReservasService);
  private readonly ref = inject(MatDialogRef<ReservarDialog, Reserva>);
  protected readonly data = inject<ReservarData>(MAT_DIALOG_DATA);
  protected readonly saving = signal(false);
  protected readonly tema = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.minLength(3), Validators.maxLength(200)],
  });

  protected confirmar(): void {
    if (this.tema.invalid) {
      this.tema.markAsTouched();
      return;
    }
    this.saving.set(true);
    this.service
      .reservar({ disponibilidadId: this.data.bloque.id, cursoId: this.data.curso.id, tema: this.tema.value.trim() })
      .subscribe({
        next: (r) => this.ref.close(r),
        // 409 (otro alumno lo tomó) o 422 (límite semanal): el interceptor muestra el mensaje
        error: () => this.ref.close(),
      });
  }
}
