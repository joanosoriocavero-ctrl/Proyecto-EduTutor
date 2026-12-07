import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Curso } from '../../../core/models/api.model';
import { CursosService } from '../../services/cursos.service';

/** HU04 - Registrar o editar un curso. */
@Component({
  selector: 'app-curso-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule],
  template: `
    <h2 mat-dialog-title>{{ curso ? 'Editar curso' : 'Registrar curso' }}</h2>
    <form [formGroup]="form" (ngSubmit)="guardar()">
      <mat-dialog-content class="dialog-form">
        <mat-form-field appearance="outline">
          <mat-label>Código</mat-label>
          <input matInput formControlName="codigo" placeholder="MAT-101" />
          <mat-error>Solo letras, números y guiones (máx. 20)</mat-error>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Nombre</mat-label>
          <input matInput formControlName="nombre" />
          <mat-error>Obligatorio (máx. 120)</mat-error>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Descripción</mat-label>
          <textarea matInput rows="3" formControlName="descripcion"></textarea>
          <mat-error>Máximo 500 caracteres</mat-error>
        </mat-form-field>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Cancelar</button>
        <button mat-flat-button type="submit" [disabled]="saving()">Guardar</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class CursoDialog {
  private readonly service = inject(CursosService);
  private readonly ref = inject(MatDialogRef<CursoDialog, Curso>);
  protected readonly curso = inject<Curso | null>(MAT_DIALOG_DATA);
  protected readonly saving = signal(false);
  protected readonly form = inject(FormBuilder).nonNullable.group({
    codigo: [this.curso?.codigo ?? '', [Validators.required, Validators.maxLength(20), Validators.pattern(/^[A-Za-z0-9-]+$/)]],
    nombre: [this.curso?.nombre ?? '', [Validators.required, Validators.maxLength(120)]],
    descripcion: [this.curso?.descripcion ?? '', Validators.maxLength(500)],
  });

  protected guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const body = { codigo: v.codigo.trim(), nombre: v.nombre.trim(), descripcion: v.descripcion.trim() || null };
    this.saving.set(true);
    const request = this.curso ? this.service.editar(this.curso.id, body) : this.service.crear(body);
    request.subscribe({
      next: (c) => this.ref.close(c),
      error: () => this.saving.set(false),
    });
  }
}
