import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatMenuModule } from '@angular/material/menu';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { debounceTime } from 'rxjs';
import { Rol } from '../../../core/models/auth.model';
import { Usuario } from '../../../core/models/api.model';
import { AuthService } from '../../../core/services/auth.service';
import { ConfirmDialog } from '../../../shared/components/confirm-dialog';
import { EstadoChip } from '../../../shared/components/estado-chip';
import { NotifyService } from '../../../shared/components/notify.service';
import { EtiquetaPipe } from '../../../shared/components/pipes';
import { UsuariosService } from '../../services/usuarios.service';
import { PasswordDialog } from './password-dialog';
import { UsuarioDialog } from './usuario-dialog';

/** Mockup M02 - Gestión de usuarios (HU02). */
@Component({
  selector: 'app-usuarios',
  imports: [
    ReactiveFormsModule,
    MatTableModule,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatMenuModule,
    MatTooltipModule,
    MatProgressBarModule,
    EstadoChip,
    EtiquetaPipe,
  ],
  template: `
    <div class="page-header">
      <h1>Usuarios</h1>
      <span class="spacer"></span>
      <button mat-flat-button (click)="abrir()"><mat-icon>person_add</mat-icon> Registrar usuario</button>
    </div>

    <form class="filters" [formGroup]="filtros">
      <mat-form-field appearance="outline">
        <mat-label>Buscar</mat-label>
        <input matInput formControlName="q" placeholder="Nombre o correo" />
        <mat-icon matSuffix>search</mat-icon>
      </mat-form-field>
      <mat-form-field appearance="outline">
        <mat-label>Rol</mat-label>
        <mat-select formControlName="rol">
          <mat-option [value]="null">Todos</mat-option>
          <mat-option value="ALUMNO">Alumno</mat-option>
          <mat-option value="TUTOR">Tutor</mat-option>
          <mat-option value="COORDINADOR">Coordinador</mat-option>
        </mat-select>
      </mat-form-field>
      <mat-form-field appearance="outline">
        <mat-label>Estado</mat-label>
        <mat-select formControlName="activo">
          <mat-option [value]="null">Todos</mat-option>
          <mat-option [value]="true">Activos</mat-option>
          <mat-option [value]="false">Inactivos</mat-option>
        </mat-select>
      </mat-form-field>
    </form>

    @if (loading()) {
      <mat-progress-bar mode="indeterminate" />
    }
    <div class="table-wrap">
      <table mat-table [dataSource]="usuarios()">
        <ng-container matColumnDef="nombre">
          <th mat-header-cell *matHeaderCellDef>Nombre</th>
          <td mat-cell *matCellDef="let u">
            {{ u.nombreCompleto }}<br /><span class="muted">{{ u.email }}</span>
          </td>
        </ng-container>
        <ng-container matColumnDef="rol">
          <th mat-header-cell *matHeaderCellDef>Rol</th>
          <td mat-cell *matCellDef="let u">{{ u.rol | etiqueta }}</td>
        </ng-container>
        <ng-container matColumnDef="perfil">
          <th mat-header-cell *matHeaderCellDef>Perfil</th>
          <td mat-cell *matCellDef="let u">
            @if (u.alumno) {
              {{ u.alumno.codigo }} · {{ u.alumno.carrera }} · ciclo {{ u.alumno.ciclo }}
            } @else if (u.tutor) {
              {{ u.tutor.especialidad }} · {{ u.tutor.maxHorasSemana }} h/sem
            }
          </td>
        </ng-container>
        <ng-container matColumnDef="estado">
          <th mat-header-cell *matHeaderCellDef>Estado</th>
          <td mat-cell *matCellDef="let u"><app-estado [valor]="u.activo ? 'ACTIVO' : 'INACTIVO'" /></td>
        </ng-container>
        <ng-container matColumnDef="acciones">
          <th mat-header-cell *matHeaderCellDef></th>
          <td mat-cell *matCellDef="let u">
            <button mat-icon-button [matMenuTriggerFor]="menu" aria-label="Acciones"><mat-icon>more_vert</mat-icon></button>
            <mat-menu #menu="matMenu">
              <button mat-menu-item (click)="abrir(u)"><mat-icon>edit</mat-icon> Editar</button>
              <button mat-menu-item (click)="restablecer(u)"><mat-icon>key</mat-icon> Restablecer contraseña</button>
              @if (u.id !== auth.user()?.id) {
                <button mat-menu-item (click)="cambiarEstado(u)">
                  <mat-icon>{{ u.activo ? 'block' : 'check_circle' }}</mat-icon> {{ u.activo ? 'Desactivar' : 'Activar' }}
                </button>
              }
            </mat-menu>
          </td>
        </ng-container>
        <tr mat-header-row *matHeaderRowDef="columnas"></tr>
        <tr mat-row *matRowDef="let row; columns: columnas"></tr>
      </table>
      @if (!loading() && usuarios().length === 0) {
        <div class="empty">No hay usuarios con esos filtros</div>
      }
    </div>
  `,
})
export class Usuarios implements OnInit {
  private readonly service = inject(UsuariosService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotifyService);
  protected readonly auth = inject(AuthService);

  protected readonly columnas = ['nombre', 'rol', 'perfil', 'estado', 'acciones'];
  protected readonly usuarios = signal<Usuario[]>([]);
  protected readonly loading = signal(false);
  protected readonly filtros = inject(FormBuilder).group({
    q: [''],
    rol: [null as Rol | null],
    activo: [null as boolean | null],
  });

  ngOnInit(): void {
    this.cargar();
    this.filtros.valueChanges.pipe(debounceTime(300)).subscribe(() => this.cargar());
  }

  protected cargar(): void {
    this.loading.set(true);
    this.service.listar(this.filtros.getRawValue()).subscribe({
      next: (us) => {
        this.usuarios.set(us);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  protected abrir(usuario?: Usuario): void {
    this.dialog
      .open(UsuarioDialog, { data: usuario ?? null })
      .afterClosed()
      .subscribe((u?: Usuario) => {
        if (u) {
          this.notify.ok(usuario ? 'Usuario actualizado' : 'Usuario registrado');
          this.cargar();
        }
      });
  }

  protected restablecer(usuario: Usuario): void {
    this.dialog
      .open(PasswordDialog, { data: usuario })
      .afterClosed()
      .subscribe((ok?: boolean) => ok && this.notify.ok('Contraseña restablecida'));
  }

  protected cambiarEstado(usuario: Usuario): void {
    const activar = !usuario.activo;
    const mensaje = activar
      ? `${usuario.nombreCompleto} podrá volver a iniciar sesión.`
      : `${usuario.nombreCompleto} no podrá iniciar sesión y se cancelarán sus reservas o sesiones futuras.`;
    this.dialog
      .open(ConfirmDialog, { data: { titulo: activar ? 'Activar usuario' : 'Desactivar usuario', mensaje, aceptar: activar ? 'Activar' : 'Desactivar' } })
      .afterClosed()
      .subscribe((ok?: boolean) => {
        if (!ok) return;
        this.service.cambiarEstado(usuario.id, activar).subscribe(() => {
          this.notify.ok(activar ? 'Usuario activado' : 'Usuario desactivado');
          this.cargar();
        });
      });
  }
}
