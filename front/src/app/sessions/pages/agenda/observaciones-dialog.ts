import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Observacion, SesionAgenda } from '../../../core/models/api.model';
import { NotifyService } from '../../../shared/components/notify.service';
import { FechaPipe } from '../../../shared/components/pipes';
import { SesionesService } from '../../services/sesiones.service';

/** Mockup M07 - Registro de observaciones de la sesión (HU11). */
@Component({
  selector: 'app-observaciones-dialog',
  imports: [ReactiveFormsModule, DatePipe, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule, FechaPipe],
  template: `
    <h2 mat-dialog-title>Observaciones de la sesión</h2>
    <mat-dialog-content class="dialog-form">
      <p>
        <strong>{{ sesion.alumno.nombreCompleto }}</strong> · {{ sesion.curso.nombre }}<br />
        <span class="muted">{{ sesion.fecha | fecha }}, {{ sesion.horaInicio }} – {{ sesion.horaFin }} · {{ sesion.tema }}</span>
      </p>

      @for (o of observaciones(); track o.id) {
        <div class="obs">
          <div>{{ o.contenido }}</div>
          @if (o.recomendacion) {
            <div class="muted"><strong>Recomendación:</strong> {{ o.recomendacion }}</div>
          }
          <small class="muted">{{ o.createdAt | date: 'dd/MM/yyyy HH:mm' }}</small>
        </div>
      }

      @if (sesion.estado === 'REALIZADA') {
        <form [formGroup]="form" (ngSubmit)="guardar()" class="dialog-form">
          <mat-form-field appearance="outline">
            <mat-label>Descripción</mat-label>
            <textarea matInput rows="3" formControlName="contenido" maxlength="1000"></textarea>
            <mat-error>La descripción es obligatoria</mat-error>
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Recomendación (opcional)</mat-label>
            <textarea matInput rows="2" formControlName="recomendacion" maxlength="1000"></textarea>
          </mat-form-field>
          <div style="text-align: right">
            <button mat-flat-button type="submit" [disabled]="saving()">Registrar observación</button>
          </div>
        </form>
      } @else {
        <p class="muted">Solo se registran observaciones en sesiones realizadas.</p>
      }
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close>Cerrar</button>
    </mat-dialog-actions>
  `,
  styles: `.obs { padding: 8px 12px; margin-bottom: 8px; border-left: 3px solid var(--mat-sys-primary);
    background: var(--mat-sys-surface-container); border-radius: 4px; }`,
})
export class ObservacionesDialog implements OnInit {
  private readonly service = inject(SesionesService);
  private readonly notify = inject(NotifyService);
  protected readonly sesion = inject<SesionAgenda>(MAT_DIALOG_DATA);
  protected readonly observaciones = signal<Observacion[]>([]);
  protected readonly saving = signal(false);
  protected readonly form = inject(FormBuilder).nonNullable.group({
    contenido: ['', [Validators.required, Validators.maxLength(1000)]],
    recomendacion: ['', Validators.maxLength(1000)],
  });

  ngOnInit(): void {
    this.service.observaciones(this.sesion.id).subscribe((os) => this.observaciones.set(os));
  }

  protected guardar(): void {
    if (this.form.invalid || !this.form.value.contenido?.trim()) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.saving.set(true);
    this.service
      .registrarObservacion(this.sesion.id, { contenido: v.contenido.trim(), recomendacion: v.recomendacion.trim() || null })
      .subscribe({
        next: (o) => {
          this.observaciones.update((os) => [...os, o]);
          this.form.reset();
          this.saving.set(false);
          this.notify.ok('Observación registrada');
        },
        error: () => this.saving.set(false),
      });
  }
}
