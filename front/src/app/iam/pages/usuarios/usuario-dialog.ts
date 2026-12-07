import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Rol } from '../../../core/models/auth.model';
import { SaveUsuario, Usuario } from '../../../core/models/api.model';
import { UsuariosService } from '../../services/usuarios.service';

export const PASSWORD_PATTERN = /^(?=.*[A-Za-z])(?=.*\d).+$/;

/** HU02 - Registrar o editar un usuario con su perfil de alumno o tutor. */
@Component({
  selector: 'app-usuario-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatSelectModule],
  template: `
    <h2 mat-dialog-title>{{ usuario ? 'Editar usuario' : 'Registrar usuario' }}</h2>
    <form [formGroup]="form" (ngSubmit)="guardar()">
      <mat-dialog-content class="dialog-form">
        <div class="form-grid">
          <mat-form-field appearance="outline">
            <mat-label>Nombres</mat-label>
            <input matInput formControlName="nombres" />
            <mat-error>Obligatorio</mat-error>
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Apellidos</mat-label>
            <input matInput formControlName="apellidos" />
            <mat-error>Obligatorio</mat-error>
          </mat-form-field>
        </div>
        <mat-form-field appearance="outline">
          <mat-label>Correo institucional</mat-label>
          <input matInput type="email" formControlName="email" />
          <mat-error>Ingrese un correo válido</mat-error>
        </mat-form-field>
        @if (!usuario) {
          <mat-form-field appearance="outline">
            <mat-label>Contraseña inicial</mat-label>
            <input matInput type="password" formControlName="password" autocomplete="new-password" />
            <mat-hint>Mín. 8, con letras y números</mat-hint>
            <mat-error>Mínimo 8 caracteres, con letras y números</mat-error>
          </mat-form-field>
        }
        <mat-form-field appearance="outline">
          <mat-label>Rol</mat-label>
          <mat-select formControlName="rol">
            <mat-option value="ALUMNO">Alumno</mat-option>
            <mat-option value="TUTOR">Tutor</mat-option>
            <mat-option value="COORDINADOR">Coordinador</mat-option>
          </mat-select>
        </mat-form-field>

        @if (form.controls.rol.value === 'ALUMNO') {
          <div class="form-grid" formGroupName="alumno">
            <mat-form-field appearance="outline">
              <mat-label>Código</mat-label>
              <input matInput formControlName="codigo" />
              <mat-error>Obligatorio</mat-error>
            </mat-form-field>
            <mat-form-field appearance="outline">
              <mat-label>Carrera</mat-label>
              <input matInput formControlName="carrera" />
              <mat-error>Obligatorio</mat-error>
            </mat-form-field>
            <mat-form-field appearance="outline">
              <mat-label>Ciclo</mat-label>
              <input matInput type="number" min="1" max="10" formControlName="ciclo" />
              <mat-error>Entre 1 y 10</mat-error>
            </mat-form-field>
          </div>
        }
        @if (form.controls.rol.value === 'TUTOR') {
          <div class="form-grid" formGroupName="tutor">
            <mat-form-field appearance="outline">
              <mat-label>Especialidad</mat-label>
              <input matInput formControlName="especialidad" />
              <mat-error>Obligatorio</mat-error>
            </mat-form-field>
            <mat-form-field appearance="outline">
              <mat-label>Horas máximas por semana</mat-label>
              <input matInput type="number" min="1" max="40" formControlName="maxHorasSemana" />
              <mat-error>Entre 1 y 40</mat-error>
            </mat-form-field>
          </div>
        }
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Cancelar</button>
        <button mat-flat-button type="submit" [disabled]="saving()">Guardar</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class UsuarioDialog {
  private readonly fb = inject(FormBuilder);
  private readonly service = inject(UsuariosService);
  private readonly ref = inject(MatDialogRef<UsuarioDialog, Usuario>);
  protected readonly usuario = inject<Usuario | null>(MAT_DIALOG_DATA);
  protected readonly saving = signal(false);

  protected readonly form = this.fb.group({
    nombres: [this.usuario?.nombres ?? '', [Validators.required, Validators.maxLength(100)]],
    apellidos: [this.usuario?.apellidos ?? '', [Validators.required, Validators.maxLength(100)]],
    email: [this.usuario?.email ?? '', [Validators.required, Validators.email, Validators.maxLength(120)]],
    password: [
      '',
      this.usuario ? [] : [Validators.required, Validators.minLength(8), Validators.maxLength(72), Validators.pattern(PASSWORD_PATTERN)],
    ],
    rol: [{ value: (this.usuario?.rol ?? 'ALUMNO') as Rol, disabled: !!this.usuario }],
    alumno: this.fb.group({
      codigo: [this.usuario?.alumno?.codigo ?? '', [Validators.required, Validators.maxLength(20)]],
      carrera: [this.usuario?.alumno?.carrera ?? '', [Validators.required, Validators.maxLength(100)]],
      ciclo: [this.usuario?.alumno?.ciclo ?? 1, [Validators.required, Validators.min(1), Validators.max(10)]],
    }),
    tutor: this.fb.group({
      especialidad: [this.usuario?.tutor?.especialidad ?? '', [Validators.required, Validators.maxLength(100)]],
      maxHorasSemana: [this.usuario?.tutor?.maxHorasSemana ?? 10, [Validators.min(1), Validators.max(40)]],
    }),
  });

  /** Solo se validan los datos del perfil que corresponde al rol. */
  private formularioValido(): boolean {
    const v = this.form.controls;
    const rol = v.rol.value;
    const base = [v.nombres, v.apellidos, v.email, v.password].every((c) => c.valid);
    if (rol === 'ALUMNO') return base && v.alumno.valid;
    if (rol === 'TUTOR') return base && v.tutor.valid;
    return base;
  }

  protected guardar(): void {
    if (!this.formularioValido()) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const body: SaveUsuario = {
      nombres: v.nombres!.trim(),
      apellidos: v.apellidos!.trim(),
      email: v.email!.trim(),
      alumno: v.rol === 'ALUMNO' ? { codigo: v.alumno.codigo!, carrera: v.alumno.carrera!, ciclo: Number(v.alumno.ciclo) } : null,
      tutor:
        v.rol === 'TUTOR'
          ? { especialidad: v.tutor.especialidad!, maxHorasSemana: v.tutor.maxHorasSemana ? Number(v.tutor.maxHorasSemana) : null }
          : null,
    };
    if (!this.usuario) {
      body.password = v.password!;
      body.rol = v.rol!;
    }
    this.saving.set(true);
    const request = this.usuario ? this.service.editar(this.usuario.id, body) : this.service.crear(body);
    request.subscribe({
      next: (u) => this.ref.close(u),
      error: () => this.saving.set(false),
    });
  }
}
