import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatTooltipModule } from '@angular/material/tooltip';
import { RouterLink } from '@angular/router';
import { EstadoAsistencia, SesionAgenda } from '../../../core/models/api.model';
import { ConfirmDialog } from '../../../shared/components/confirm-dialog';
import { EstadoChip } from '../../../shared/components/estado-chip';
import { NotifyService } from '../../../shared/components/notify.service';
import { EtiquetaPipe, FechaPipe } from '../../../shared/components/pipes';
import { etiqueta } from '../../../shared/utils/etiquetas';
import { hoy, inicioSemana, minutosEntre, sumarDias } from '../../../shared/utils/fechas';
import { SesionesService } from '../../services/sesiones.service';
import { ObservacionesDialog } from './observaciones-dialog';

type Vista = 'dia' | 'semana';

/** Total de sesiones y horas programadas (excluye canceladas). */
export function resumenAgenda(sesiones: SesionAgenda[]): { sesiones: number; horas: number; pendientes: number } {
  const vigentes = sesiones.filter((s) => s.estado !== 'CANCELADA' && s.estado !== 'CANCELADA_TARDIA');
  const minutos = vigentes.reduce((acc, s) => acc + minutosEntre(s.horaInicio, s.horaFin), 0);
  return {
    sesiones: vigentes.length,
    horas: Math.round((minutos / 60) * 10) / 10,
    pendientes: vigentes.filter((s) => s.estado === 'RESERVADA').length,
  };
}

/** Mockup M06 - Agenda del tutor (HU09) y registro de asistencia (HU10). */
@Component({
  selector: 'app-agenda',
  imports: [
    FormsModule,
    RouterLink,
    MatCardModule,
    MatButtonModule,
    MatButtonToggleModule,
    MatIconModule,
    MatMenuModule,
    MatTooltipModule,
    EstadoChip,
    EtiquetaPipe,
    FechaPipe,
  ],
  template: `
    <div class="page-header">
      <h1>Mi agenda</h1>
      <span class="spacer"></span>
      <mat-button-toggle-group [ngModel]="vista()" (ngModelChange)="cambiarVista($event)" aria-label="Vista">
        <mat-button-toggle value="dia">Día</mat-button-toggle>
        <mat-button-toggle value="semana">Semana</mat-button-toggle>
      </mat-button-toggle-group>
    </div>

    <div class="page-header">
      <button mat-icon-button (click)="mover(-1)" aria-label="Anterior"><mat-icon>chevron_left</mat-icon></button>
      <strong>
        @if (vista() === 'dia') {
          {{ desde() | fecha }}
        } @else {
          Semana del {{ desde() | fecha }} al {{ hasta() | fecha }}
        }
      </strong>
      <button mat-icon-button (click)="mover(1)" aria-label="Siguiente"><mat-icon>chevron_right</mat-icon></button>
      <button mat-button (click)="irAHoy()">Hoy</button>
    </div>

    <div class="kpis">
      <mat-card appearance="outlined"><mat-card-content>
        <div class="kpi-value">{{ resumen().sesiones }}</div><div class="kpi-label">Sesiones programadas</div>
      </mat-card-content></mat-card>
      <mat-card appearance="outlined"><mat-card-content>
        <div class="kpi-value">{{ resumen().horas }}</div><div class="kpi-label">Horas programadas</div>
      </mat-card-content></mat-card>
      <mat-card appearance="outlined"><mat-card-content>
        <div class="kpi-value">{{ resumen().pendientes }}</div><div class="kpi-label">Por atender</div>
      </mat-card-content></mat-card>
    </div>

    @for (s of sesiones(); track s.id) {
      <mat-card appearance="outlined" class="sesion">
        <div class="hora">
          @if (vista() === 'semana') {
            <small>{{ s.fecha | fecha }}</small>
          }
          <strong>{{ s.horaInicio }}</strong>
          <span class="muted">{{ s.horaFin }}</span>
        </div>
        <div class="detalle">
          <div>
            <strong>{{ s.alumno.nombreCompleto }}</strong>
            <span class="muted"> · {{ s.alumno.codigo }} · {{ s.modalidad | etiqueta }}</span>
          </div>
          <div>{{ s.curso.nombre }} — <span class="muted">{{ s.tema }}</span></div>
          <div class="estado">
            <app-estado [valor]="s.estado" />
            @if (s.asistencia) {
              <app-estado [valor]="s.asistencia.estado" />
            }
          </div>
        </div>
        <div class="acciones">
          @if (s.puedeRegistrarAsistencia) {
            <button mat-flat-button [matMenuTriggerFor]="asis"><mat-icon>how_to_reg</mat-icon> Asistencia</button>
            <mat-menu #asis="matMenu">
              @for (e of estadosAsistencia; track e) {
                <button mat-menu-item (click)="registrarAsistencia(s, e)">{{ e | etiqueta }}</button>
              }
            </mat-menu>
          }
          @if (s.estado === 'REALIZADA') {
            <button mat-stroked-button (click)="observaciones(s)"><mat-icon>edit_note</mat-icon> Observaciones</button>
          }
          <a mat-icon-button [routerLink]="['/historial', s.alumno.id]" matTooltip="Historial del alumno">
            <mat-icon>history</mat-icon>
          </a>
        </div>
      </mat-card>
    } @empty {
      <div class="empty">No tienes sesiones {{ vista() === 'dia' ? 'este día' : 'esta semana' }}</div>
    }
  `,
  styles: `
    .sesion { display: flex; flex-direction: row; gap: 20px; align-items: center; padding: 16px 20px; margin-bottom: 10px; flex-wrap: wrap; }
    .hora { display: flex; flex-direction: column; min-width: 96px; padding-right: 20px; border-right: 1px solid var(--app-hairline); }
    .hora strong { font-size: 20px; font-weight: 600; color: var(--g-blue); letter-spacing: -0.01em; }
    .hora small { font-size: 12px; color: var(--app-text-2); text-transform: capitalize; }
    .detalle { flex: 1; display: flex; flex-direction: column; gap: 4px; min-width: 220px; }
    .estado { display: flex; gap: 6px; }
    .acciones { display: flex; gap: 8px; align-items: center; }
  `,
})
export class Agenda implements OnInit {
  private readonly service = inject(SesionesService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotifyService);

  protected readonly estadosAsistencia: EstadoAsistencia[] = ['ASISTIO', 'TARDANZA', 'NO_ASISTIO'];
  protected readonly vista = signal<Vista>('dia');
  protected readonly desde = signal(hoy());
  protected readonly hasta = computed(() => (this.vista() === 'dia' ? this.desde() : sumarDias(this.desde(), 6)));
  protected readonly sesiones = signal<SesionAgenda[]>([]);
  protected readonly resumen = computed(() => resumenAgenda(this.sesiones()));

  ngOnInit(): void {
    this.cargar();
  }

  protected cambiarVista(vista: Vista): void {
    this.vista.set(vista);
    this.desde.set(vista === 'semana' ? inicioSemana(this.desde()) : hoy());
    this.cargar();
  }

  protected mover(paso: number): void {
    this.desde.set(sumarDias(this.desde(), paso * (this.vista() === 'dia' ? 1 : 7)));
    this.cargar();
  }

  protected irAHoy(): void {
    this.desde.set(this.vista() === 'dia' ? hoy() : inicioSemana(hoy()));
    this.cargar();
  }

  protected cargar(): void {
    this.service.agenda(this.desde(), this.hasta()).subscribe((ss) => this.sesiones.set(ss));
  }

  protected registrarAsistencia(sesion: SesionAgenda, estado: EstadoAsistencia): void {
    this.dialog
      .open(ConfirmDialog, {
        data: {
          titulo: 'Registrar asistencia',
          mensaje: `${sesion.alumno.nombreCompleto}: ${etiqueta(estado)}. La asistencia solo se registra una vez.`,
          aceptar: 'Registrar',
        },
      })
      .afterClosed()
      .subscribe((ok?: boolean) => {
        if (!ok) return;
        this.service.registrarAsistencia(sesion.id, estado).subscribe(() => {
          this.notify.ok('Asistencia registrada');
          this.cargar();
        });
      });
  }

  protected observaciones(sesion: SesionAgenda): void {
    this.dialog.open(ObservacionesDialog, { data: sesion, width: '560px' });
  }
}
