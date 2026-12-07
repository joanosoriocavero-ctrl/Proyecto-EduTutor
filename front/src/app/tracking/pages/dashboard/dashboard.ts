import { DecimalPipe } from '@angular/common';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { Dashboard } from '../../../core/models/api.model';
import { hoy, sumarDias } from '../../../shared/utils/fechas';
import { ReportesService } from '../../services/reportes.service';

/** Mockup M09 - Dashboard de indicadores (HU15). Por defecto, los últimos 30 días. */
@Component({
  selector: 'app-dashboard',
  imports: [ReactiveFormsModule, DecimalPipe, MatCardModule, MatFormFieldModule, MatInputModule, MatButtonModule, MatIconModule],
  template: `
    <div class="page-header">
      <h1>Dashboard</h1>
      <span class="spacer"></span>
      <form class="filters" [formGroup]="rango" (ngSubmit)="cargar()">
        <mat-form-field appearance="outline" subscriptSizing="dynamic">
          <mat-label>Desde</mat-label>
          <input matInput type="date" formControlName="desde" />
        </mat-form-field>
        <mat-form-field appearance="outline" subscriptSizing="dynamic">
          <mat-label>Hasta</mat-label>
          <input matInput type="date" formControlName="hasta" />
        </mat-form-field>
        <button mat-flat-button type="submit"><mat-icon>refresh</mat-icon> Consultar</button>
      </form>
    </div>

    @if (data(); as d) {
      <div class="kpis">
        <mat-card appearance="outlined"><mat-card-content>
          <div class="kpi-value">{{ d.sesiones.realizadas }}</div><div class="kpi-label">Sesiones realizadas</div>
        </mat-card-content></mat-card>
        <mat-card appearance="outlined"><mat-card-content>
          <div class="kpi-value">{{ d.tasaAsistencia | number: '1.0-1' }}%</div><div class="kpi-label">Tasa de asistencia</div>
        </mat-card-content></mat-card>
        <mat-card appearance="outlined"><mat-card-content>
          <div class="kpi-value">{{ d.satisfaccionPromedio | number: '1.1-1' }} / 5</div>
          <div class="kpi-label">Satisfacción ({{ d.totalEvaluaciones }} evaluaciones)</div>
        </mat-card-content></mat-card>
        <mat-card appearance="outlined"><mat-card-content>
          <div class="kpi-value">{{ d.alertasActivas }}</div><div class="kpi-label">Alertas activas · {{ d.alumnosEnRiesgo }} alumnos</div>
        </mat-card-content></mat-card>
        <mat-card appearance="outlined"><mat-card-content>
          <div class="kpi-value">{{ d.horasTotales | number: '1.0-1' }}</div><div class="kpi-label">Horas de tutoría</div>
        </mat-card-content></mat-card>
      </div>

      <div class="grid">
        <mat-card appearance="outlined">
          <mat-card-header><mat-card-title>Horas por tutor</mat-card-title></mat-card-header>
          <mat-card-content>
            @for (t of d.horasPorTutor; track t.tutorId) {
              <div class="bar-row">
                <span class="bar-label">{{ t.nombreCompleto }}</span>
                <div class="bar-track"><div class="bar" [style.width.%]="(t.horas / maxHoras()) * 100" [style.background]="colorTutor($index)"></div></div>
                <span class="bar-value">{{ t.horas | number: '1.0-1' }} h · {{ t.sesionesRealizadas }}</span>
              </div>
            } @empty {
              <div class="empty">Sin sesiones realizadas en el rango</div>
            }
          </mat-card-content>
        </mat-card>

        <mat-card appearance="outlined">
          <mat-card-header><mat-card-title>Sesiones por estado</mat-card-title></mat-card-header>
          <mat-card-content>
            @for (e of estados(); track e.label) {
              <div class="bar-row">
                <span class="bar-label">{{ e.label }}</span>
                <div class="bar-track"><div class="bar" [style.width.%]="d.sesiones.programadas ? (e.valor / d.sesiones.programadas) * 100 : 0" [style.background]="e.color"></div></div>
                <span class="bar-value">{{ e.valor }}</span>
              </div>
            }
            <p class="muted">Total programadas: {{ d.sesiones.programadas }}</p>
          </mat-card-content>
        </mat-card>
      </div>
    }
  `,
  styles: `
    .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(340px, 1fr)); gap: 12px; }
    .bar-row { display: grid; grid-template-columns: 140px 1fr 90px; gap: 8px; align-items: center; margin: 8px 0; }
    .bar-label { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .bar-track { height: 10px; border-radius: 999px; background: #f2f2f7; }
    .bar { height: 100%; border-radius: 999px; min-width: 4px; transition: width .4s ease; }
    .bar-value { text-align: right; font-size: 12px; color: var(--app-text-2); }
  `,
})
export class DashboardPage implements OnInit {
  private readonly service = inject(ReportesService);

  protected readonly data = signal<Dashboard | null>(null);
  protected readonly rango = inject(FormBuilder).nonNullable.group({ desde: sumarDias(hoy(), -30), hasta: hoy() });
  protected readonly maxHoras = computed(() => Math.max(1, ...(this.data()?.horasPorTutor.map((t) => t.horas) ?? [])));
  protected readonly estados = computed(() => {
    const s = this.data()?.sesiones;
    if (!s) return [];
    return [
      { label: 'Realizadas', valor: s.realizadas, color: 'var(--g-green)' },
      { label: 'No asistió', valor: s.noAsistio, color: 'var(--g-red)' },
      { label: 'Pendientes', valor: s.pendientes, color: 'var(--g-blue)' },
      { label: 'Canceladas', valor: s.canceladas, color: '#c7c7cc' },
      { label: 'Cancel. tardías', valor: s.canceladasTardias, color: 'var(--g-yellow)' },
    ];
  });

  private readonly colores = ['var(--g-blue)', 'var(--g-red)', 'var(--g-yellow)', 'var(--g-green)'];
  protected colorTutor(i: number): string {
    return this.colores[i % this.colores.length];
  }

  ngOnInit(): void {
    this.cargar();
  }

  protected cargar(): void {
    const { desde, hasta } = this.rango.getRawValue();
    this.service.dashboard(desde, hasta).subscribe((d) => this.data.set(d));
  }
}
