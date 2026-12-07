import { Component, inject, OnInit, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { RouterLink } from '@angular/router';
import { EstadoSesion, Evaluacion, Reserva } from '../../../core/models/api.model';
import { ConfirmDialog } from '../../../shared/components/confirm-dialog';
import { EstadoChip } from '../../../shared/components/estado-chip';
import { NotifyService } from '../../../shared/components/notify.service';
import { EtiquetaPipe, FechaPipe } from '../../../shared/components/pipes';
import { fechaHora } from '../../../shared/utils/fechas';
import { EvaluarDialog } from '../../../tracking/pages/evaluar-dialog';
import { EvaluacionesService } from '../../../tracking/services/evaluaciones.service';
import { ReservasService } from '../../services/reservas.service';
import { ReprogramarDialog } from './reprogramar-dialog';

const HORA = 3_600_000;

/** Reglas de la UI (el backend vuelve a validarlas). */
export function horasParaInicio(r: Reserva, ahora = new Date()): number {
  return (fechaHora(r.fecha, r.horaInicio).getTime() - ahora.getTime()) / HORA;
}

export function puedeModificar(r: Reserva, ahora = new Date()): boolean {
  return r.estado === 'RESERVADA' && horasParaInicio(r, ahora) > 0;
}

/** HU16: sesión realizada y dentro de los 7 días posteriores a su fin. */
export function puedeEvaluar(r: Reserva, ahora = new Date()): boolean {
  if (r.estado !== 'REALIZADA') return false;
  const fin = fechaHora(r.fecha, r.horaFin).getTime();
  return ahora.getTime() >= fin && ahora.getTime() - fin <= 7 * 24 * HORA;
}

/** Mockup M05 - Mis reservas: cancelar, reprogramar (HU08) y evaluar (HU16). */
@Component({
  selector: 'app-mis-reservas',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatTableModule,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatSelectModule,
    MatTooltipModule,
    EstadoChip,
    EtiquetaPipe,
    FechaPipe,
  ],
  template: `
    <div class="page-header">
      <h1>Mis reservas</h1>
      <span class="spacer"></span>
      <a mat-stroked-button routerLink="/historial"><mat-icon>history</mat-icon> Mi historial</a>
      <a mat-flat-button routerLink="/tutores"><mat-icon>add</mat-icon> Nueva reserva</a>
    </div>
    <div class="filters">
      <mat-form-field appearance="outline">
        <mat-label>Estado</mat-label>
        <mat-select [formControl]="estado">
          <mat-option [value]="null">Todas</mat-option>
          @for (e of estados; track e) {
            <mat-option [value]="e">{{ e | etiqueta }}</mat-option>
          }
        </mat-select>
      </mat-form-field>
    </div>
    <div class="table-wrap">
      <table mat-table [dataSource]="reservas()">
        <ng-container matColumnDef="fecha">
          <th mat-header-cell *matHeaderCellDef>Fecha y hora</th>
          <td mat-cell *matCellDef="let r">
            {{ r.fecha | fecha }}<br /><span class="muted">{{ r.horaInicio }} – {{ r.horaFin }} · {{ r.modalidad | etiqueta }}</span>
          </td>
        </ng-container>
        <ng-container matColumnDef="curso">
          <th mat-header-cell *matHeaderCellDef>Curso y tutor</th>
          <td mat-cell *matCellDef="let r">
            {{ r.curso.nombre }}<br /><span class="muted">{{ r.tutor.nombreCompleto }}</span>
          </td>
        </ng-container>
        <ng-container matColumnDef="tema">
          <th mat-header-cell *matHeaderCellDef>Tema</th>
          <td mat-cell *matCellDef="let r">{{ r.tema }}</td>
        </ng-container>
        <ng-container matColumnDef="estado">
          <th mat-header-cell *matHeaderCellDef>Estado</th>
          <td mat-cell *matCellDef="let r">
            <app-estado [valor]="r.estado" />
            @if (evaluadas().has(r.id)) {
              <span class="muted"> · evaluada</span>
            }
          </td>
        </ng-container>
        <ng-container matColumnDef="acciones">
          <th mat-header-cell *matHeaderCellDef></th>
          <td mat-cell *matCellDef="let r">
            @if (puedeModificar(r)) {
              <button mat-icon-button (click)="reprogramar(r)" matTooltip="Reprogramar"><mat-icon>event_repeat</mat-icon></button>
              <button mat-icon-button (click)="cancelar(r)" matTooltip="Cancelar"><mat-icon>event_busy</mat-icon></button>
            }
            @if (puedeEvaluar(r) && !evaluadas().has(r.id)) {
              <button mat-stroked-button (click)="evaluar(r)"><mat-icon>star</mat-icon> Evaluar</button>
            }
          </td>
        </ng-container>
        <tr mat-header-row *matHeaderRowDef="columnas"></tr>
        <tr mat-row *matRowDef="let row; columns: columnas"></tr>
      </table>
      @if (reservas().length === 0) {
        <div class="empty">No tienes reservas{{ estado.value ? ' en ese estado' : '' }}</div>
      }
    </div>
  `,
})
export class MisReservas implements OnInit {
  private readonly service = inject(ReservasService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotifyService);
  private readonly evaluaciones = inject(EvaluacionesService);

  protected readonly columnas = ['fecha', 'curso', 'tema', 'estado', 'acciones'];
  protected readonly estados: EstadoSesion[] = ['RESERVADA', 'REALIZADA', 'NO_ASISTIO', 'CANCELADA', 'CANCELADA_TARDIA'];
  protected readonly estado = new FormControl<EstadoSesion | null>(null);
  protected readonly reservas = signal<Reserva[]>([]);
  /** Sesiones que ya tienen evaluación. */
  protected readonly evaluadas = signal(new Set<number>());
  protected readonly puedeModificar = puedeModificar;
  protected readonly puedeEvaluar = puedeEvaluar;

  ngOnInit(): void {
    this.cargar();
    this.estado.valueChanges.subscribe(() => this.cargar());
  }

  protected cargar(): void {
    this.service.mias(this.estado.value).subscribe((rs) => {
      this.reservas.set(rs);
      this.marcarEvaluadas(rs);
    });
  }

  /** Consulta solo las sesiones que aún podrían evaluarse. */
  private marcarEvaluadas(rs: Reserva[]): void {
    for (const r of rs.filter((x) => puedeEvaluar(x))) {
      this.evaluaciones.obtener(r.id).subscribe((e) => e && this.evaluadas.update((s) => new Set(s).add(r.id)));
    }
  }

  protected cancelar(r: Reserva): void {
    const tardia = horasParaInicio(r) < 24;
    const mensaje = tardia
      ? 'Faltan menos de 24 horas: la sesión quedará como cancelación tardía y se registrará en los indicadores.'
      : 'El horario quedará libre para otros alumnos.';
    this.dialog
      .open(ConfirmDialog, { data: { titulo: 'Cancelar reserva', mensaje, aceptar: 'Cancelar reserva' } })
      .afterClosed()
      .subscribe((ok?: boolean) => {
        if (!ok) return;
        this.service.cancelar(r.id).subscribe((res) => {
          this.notify.ok(res.estado === 'CANCELADA_TARDIA' ? 'Reserva cancelada (tardía)' : 'Reserva cancelada');
          this.cargar();
        });
      });
  }

  protected reprogramar(r: Reserva): void {
    this.dialog
      .open(ReprogramarDialog, { data: r })
      .afterClosed()
      .subscribe((res?: Reserva) => {
        if (res) {
          this.notify.ok('Reserva reprogramada');
          this.cargar();
        }
      });
  }

  protected evaluar(r: Reserva): void {
    this.dialog
      .open(EvaluarDialog, { data: r })
      .afterClosed()
      .subscribe((e?: Evaluacion | null) => {
        if (e === undefined) return;
        if (e) this.notify.ok('¡Gracias por tu evaluación!');
        this.evaluadas.update((s) => new Set(s).add(r.id));
      });
  }
}
