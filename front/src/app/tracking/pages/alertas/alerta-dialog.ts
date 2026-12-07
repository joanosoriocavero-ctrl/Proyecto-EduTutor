import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { map, Observable } from 'rxjs';
import { AlertaRiesgo, AlumnoResumen } from '../../../core/models/api.model';
import { AuthService } from '../../../core/services/auth.service';
import { UsuariosService } from '../../../iam/services/usuarios.service';
import { SesionesService } from '../../../sessions/services/sesiones.service';
import { EtiquetaPipe } from '../../../shared/components/pipes';
import { hoy, sumarDias } from '../../../shared/utils/fechas';
import { AlertasService } from '../../services/alertas.service';

export const MOTIVOS = ['BAJO_RENDIMIENTO', 'INASISTENCIA', 'PROBLEMAS_PERSONALES', 'DESMOTIVACION', 'OTRO'];

/** Alumnos sin repetir, ordenados por nombre. */
export function alumnosUnicos(alumnos: AlumnoResumen[]): AlumnoResumen[] {
  const porId = new Map(alumnos.map((a) => [a.id, a]));
  return [...porId.values()].sort((a, b) => a.nombreCompleto.localeCompare(b.nombreCompleto));
}

/** HU13 - Registrar alerta manual. Puede venir con el alumno ya elegido. */
@Component({
  selector: 'app-alerta-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatSelectModule, EtiquetaPipe],
  template: `
    <h2 mat-dialog-title>Registrar alerta de riesgo</h2>
    <form [formGroup]="form" (ngSubmit)="guardar()">
      <mat-dialog-content class="dialog-form">
        <mat-form-field appearance="outline">
          <mat-label>Alumno</mat-label>
          <mat-select formControlName="alumnoId">
            @for (a of alumnos(); track a.id) {
              <mat-option [value]="a.id">{{ a.nombreCompleto }} · {{ a.codigo }}</mat-option>
            } @empty {
              <mat-option disabled>{{ esTutor ? 'No atendiste alumnos en los últimos 90 días' : 'No hay alumnos activos' }}</mat-option>
            }
          </mat-select>
          <mat-error>Seleccione un alumno</mat-error>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Motivo</mat-label>
          <mat-select formControlName="motivo">
            @for (m of motivos; track m) {
              <mat-option [value]="m">{{ m | etiqueta }}</mat-option>
            }
          </mat-select>
          <mat-error>Seleccione un motivo</mat-error>
        </mat-form-field>
        <mat-form-field appearance="outline">
          <mat-label>Descripción</mat-label>
          <textarea matInput rows="4" formControlName="descripcion" maxlength="1000"></textarea>
        </mat-form-field>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" mat-dialog-close>Cancelar</button>
        <button mat-flat-button type="submit" [disabled]="saving()">Registrar</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class AlertaDialog implements OnInit {
  private readonly service = inject(AlertasService);
  private readonly usuarios = inject(UsuariosService);
  private readonly sesiones = inject(SesionesService);
  private readonly ref = inject(MatDialogRef<AlertaDialog, AlertaRiesgo>);
  private readonly preseleccion = inject<AlumnoResumen | null>(MAT_DIALOG_DATA);

  protected readonly esTutor = inject(AuthService).hasRole('TUTOR');
  protected readonly motivos = MOTIVOS;
  protected readonly alumnos = signal<AlumnoResumen[]>(this.preseleccion ? [this.preseleccion] : []);
  protected readonly saving = signal(false);
  protected readonly form = inject(FormBuilder).group({
    alumnoId: [this.preseleccion?.id ?? (null as number | null), Validators.required],
    motivo: ['', Validators.required],
    descripcion: ['', Validators.maxLength(1000)],
  });

  ngOnInit(): void {
    this.cargarAlumnos().subscribe((as) => this.alumnos.set(alumnosUnicos([...this.alumnos(), ...as])));
  }

  /** El coordinador elige entre todos los alumnos; el tutor, entre los que atendió recientemente. */
  private cargarAlumnos(): Observable<AlumnoResumen[]> {
    if (this.esTutor) {
      return this.sesiones.agenda(sumarDias(hoy(), -90), sumarDias(hoy(), 30)).pipe(map((ss) => ss.map((s) => s.alumno)));
    }
    return this.usuarios.listar({ rol: 'ALUMNO', activo: true }).pipe(
      map((us) =>
        us
          .filter((u) => u.alumno)
          .map((u) => ({ id: u.alumno!.id, codigo: u.alumno!.codigo, nombreCompleto: u.nombreCompleto, carrera: u.alumno!.carrera, ciclo: u.alumno!.ciclo })),
      ),
    );
  }

  protected guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.saving.set(true);
    this.service.crear({ alumnoId: v.alumnoId!, motivo: v.motivo!, descripcion: v.descripcion?.trim() || null }).subscribe({
      next: (a) => this.ref.close(a),
      error: () => this.saving.set(false),
    });
  }
}
