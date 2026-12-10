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

        <mat-card appearance="outlined">
          <mat-card-header><mat-card-title>Distribución de sesiones</mat-card-title></mat-card-header>
          <mat-card-content class="donut-wrap">
            <svg class="donut" viewBox="0 0 42 42" role="img" [attr.aria-label]="'Total de sesiones: ' + totalSesiones()">
              <circle cx="21" cy="21" r="15.9155" fill="none" stroke="#f2f2f7" stroke-width="6" />
              @for (s of segmentos(); track s.label) {
                <circle class="segmento" cx="21" cy="21" r="15.9155" fill="none" [attr.stroke]="s.color" stroke-width="6"
                  pathLength="100" [attr.stroke-dasharray]="s.pct + ' ' + (100 - s.pct)" [attr.stroke-dashoffset]="25 - s.inicio">
                  <title>{{ s.label }}: {{ s.valor }}</title>
                </circle>
              }
              <text x="21" y="21" class="donut-total">{{ totalSesiones() }}</text>
              <text x="21" y="26.5" class="donut-sub">sesiones</text>
            </svg>
            <ul class="legend">
              @for (e of estados(); track e.label) {
                <li><span class="dot" [style.background]="e.color"></span>{{ e.label }}
                  <span class="legend-value">{{ e.valor }} · {{ porcentaje(e.valor) | number: '1.0-0' }}%</span></li>
              }
            </ul>
          </mat-card-content>
        </mat-card>

        <mat-card appearance="outlined">
          <mat-card-header><mat-card-title>Indicadores de calidad</mat-card-title></mat-card-header>
          <mat-card-content class="gauges">
            @for (g of medidores(); track g.label) {
              <div class="gauge">
                <svg viewBox="0 0 100 58" role="img" [attr.aria-label]="g.label">
                  <path d="M 10 50 A 40 40 0 0 1 90 50" fill="none" stroke="#f2f2f7" stroke-width="10" stroke-linecap="round" />
                  <path class="gauge-fill" d="M 10 50 A 40 40 0 0 1 90 50" fill="none" [attr.stroke]="g.color" stroke-width="10"
                    stroke-linecap="round" pathLength="100" [attr.stroke-dasharray]="g.pct + ' 100'" />
                  <text x="50" y="46" class="gauge-value">{{ g.texto }}</text>
                </svg>
                <div class="gauge-label">{{ g.label }}</div>
              </div>
            }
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
    .donut-wrap { display: flex; align-items: center; gap: 20px; flex-wrap: wrap; }
    .donut { width: 160px; height: 160px; flex: none; }
    .segmento { transition: stroke-dasharray .4s ease; }
    .donut-total { font-size: 8px; font-weight: 600; text-anchor: middle; fill: var(--app-text); }
    .donut-sub { font-size: 3.5px; text-anchor: middle; fill: var(--app-text-2); }
    .legend { list-style: none; padding: 0; margin: 0; flex: 1; min-width: 160px; }
    .legend li { display: flex; align-items: center; gap: 8px; margin: 6px 0; font-size: 13px; }
    .legend-value { margin-left: auto; color: var(--app-text-2); font-size: 12px; }
    .dot { width: 10px; height: 10px; border-radius: 50%; flex: none; }
    .gauges { display: grid; grid-template-columns: repeat(auto-fit, minmax(140px, 1fr)); gap: 12px; }
    .gauge { text-align: center; }
    .gauge svg { width: 100%; max-width: 200px; }
    .gauge-fill { transition: stroke-dasharray .4s ease; }
    .gauge-value { font-size: 14px; font-weight: 600; text-anchor: middle; fill: var(--app-text); }
    .gauge-label { font-size: 13px; color: var(--app-text-2); }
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

  /** Todas las sesiones del rango, incluidas las canceladas. */
  protected readonly totalSesiones = computed(() => this.estados().reduce((total, e) => total + e.valor, 0));

  /** Arcos del gráfico de dona: porcentaje de cada estado y dónde empieza (en %). */
  protected readonly segmentos = computed(() => {
    const total = this.totalSesiones();
    let inicio = 0;
    return this.estados()
      .filter((e) => e.valor > 0)
      .map((e) => {
        const pct = (e.valor / total) * 100;
        const segmento = { ...e, pct, inicio };
        inicio += pct;
        return segmento;
      });
  });

  /** Medidores semicirculares: asistencia (0-100 %), satisfacción (0-5) y realizadas sobre lo reservado. */
  protected readonly medidores = computed(() => {
    const d = this.data();
    if (!d) return [];
    const cumplimiento = d.sesiones.programadas ? (d.sesiones.realizadas / d.sesiones.programadas) * 100 : 0;
    return [
      { label: 'Tasa de asistencia', pct: d.tasaAsistencia, texto: `${Math.round(d.tasaAsistencia)}%`, color: this.colorNivel(d.tasaAsistencia) },
      {
        label: 'Satisfacción promedio',
        pct: (d.satisfaccionPromedio / 5) * 100,
        texto: `${d.satisfaccionPromedio.toFixed(1)} / 5`,
        color: this.colorNivel((d.satisfaccionPromedio / 5) * 100),
      },
      { label: 'Sesiones completadas', pct: cumplimiento, texto: `${Math.round(cumplimiento)}%`, color: this.colorNivel(cumplimiento) },
    ];
  });

  protected porcentaje(valor: number): number {
    const total = this.totalSesiones();
    return total ? (valor / total) * 100 : 0;
  }

  /** Verde desde 80 %, amarillo desde 60 %, rojo por debajo. */
  private colorNivel(pct: number): string {
    if (pct >= 80) return 'var(--g-green)';
    if (pct >= 60) return 'var(--g-yellow)';
    return 'var(--g-red)';
  }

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
