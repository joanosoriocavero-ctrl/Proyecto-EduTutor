import { Component, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Usuario } from '../../../core/models/api.model';
import { UsuariosService } from '../../services/usuarios.service';
import { PASSWORD_PATTERN } from './usuario-dialog';

/** HU02 - El coordinador restablece la contraseña de un usuario. */
@Component({
  selector: 'app-password-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule],
  template: `
    <h2 mat-dialog-title>Restablecer contraseña</h2>
    <mat-dialog-content class="dialog-form">
      <p class="muted">{{ usuario.nombreCompleto }} · {{ usuario.email }}</p>
      <mat-form-field appearance="outline">
        <mat-label>Nueva contraseña</mat-label>
        <input matInput type="password" [formControl]="password" autocomplete="new-password" />
        <mat-error>Mínimo 8 caracteres, con letras y números</mat-error>
      </mat-form-field>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close>Cancelar</button>
      <button mat-flat-button (click)="guardar()" [disabled]="saving()">Guardar</button>
    </mat-dialog-actions>
  `,
})
export class PasswordDialog {
  private readonly service = inject(UsuariosService);
  private readonly ref = inject(MatDialogRef<PasswordDialog, boolean>);
  protected readonly usuario = inject<Usuario>(MAT_DIALOG_DATA);
  protected readonly saving = signal(false);
  protected readonly password = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.minLength(8), Validators.maxLength(72), Validators.pattern(PASSWORD_PATTERN)],
  });

  protected guardar(): void {
    if (this.password.invalid) {
      this.password.markAsTouched();
      return;
    }
    this.saving.set(true);
    this.service.restablecerPassword(this.usuario.id, this.password.value).subscribe({
      next: () => this.ref.close(true),
      error: () => this.saving.set(false),
    });
  }
}
