import { DatePipe } from '@angular/common';
import { Component, effect, inject, input, signal } from '@angular/core';
import { MatCardModule } from '@angular/material/card';
import { MatExpansionModule } from '@angular/material/expansion';
import { MatIconModule } from '@angular/material/icon';
import { Historial } from '../../../core/models/api.model';
import { EstadoChip } from '../../../shared/components/estado-chip';
import { EtiquetaPipe, FechaPipe } from '../../../shared/components/pipes';
import { SesionesService } from '../../services/sesiones.service';

/** HU12 - Historial de tutorías: el alumno ve el suyo; tutor y coordinador, el de un alumno (/historial/:alumnoId). */
@Component({
  selector: 'app-historial',
  imports: [DatePipe, MatCardModule, MatExpansionModule, MatIconModule, EstadoChip, EtiquetaPipe, FechaPipe],
  template: `
    <div class="page-header">
      <h1>{{ alumnoId() ? 'Historial del alumno' : 'Mi historial' }}</h1>
    </div>

    @if (historial(); as h) {
      <mat-card appearance="outlined" style="margin-bottom: 16px">
        <mat-card-header>
          <mat-icon mat-card-avatar>school</mat-icon>
          <mat-card-title>{{ h.alumno.nombreCompleto }}</mat-card-title>
          <mat-card-subtitle>
            {{ h.alumno.codigo }} · {{ h.alumno.carrera }} · ciclo {{ h.alumno.ciclo }} · {{ h.totalSesiones }} sesiones
          </mat-card-subtitle>
        </mat-card-header>
      </mat-card>

      <mat-accordion multi>
        @for (s of h.sesiones; track s.id) {
          <mat-expansion-panel [disabled]="s.observaciones.length === 0" hideToggle>
            <mat-expansion-panel-header>
              <mat-panel-title>
                {{ s.fecha | fecha }} · {{ s.horaInicio }} — {{ s.curso.nombre }}
              </mat-panel-title>
              <mat-panel-description class="desc">
                <span>{{ s.tutor.nombreCompleto }}</span>
                <app-estado [valor]="s.estado" />
                @if (s.asistencia) {
                  <app-estado [valor]="s.asistencia" />
                }
                @if (s.observaciones.length) {
                  <mat-icon>chat</mat-icon>{{ s.observaciones.length }}
                }
              </mat-panel-description>
            </mat-expansion-panel-header>
            <p class="muted">Tema: {{ s.tema }} · {{ s.modalidad | etiqueta }}</p>
            @for (o of s.observaciones; track o.id) {
              <div class="obs">
                <div>{{ o.contenido }}</div>
                @if (o.recomendacion) {
                  <div class="muted"><strong>Recomendación:</strong> {{ o.recomendacion }}</div>
                }
                <small class="muted">{{ o.createdAt | date: 'dd/MM/yyyy HH:mm' }}</small>
              </div>
            }
          </mat-expansion-panel>
        } @empty {
          <div class="empty">Aún no hay sesiones registradas</div>
        }
      </mat-accordion>
    } @else if (error()) {
      <div class="empty">No tienes permiso para ver este historial o el alumno no existe</div>
    }
  `,
  styles: `
    .desc { display: flex; gap: 8px; align-items: center; justify-content: flex-end; }
    .obs { padding: 8px 12px; margin-bottom: 8px; border-left: 3px solid var(--mat-sys-primary);
      background: var(--mat-sys-surface-container); border-radius: 4px; }
  `,
})
export class HistorialPage {
  private readonly service = inject(SesionesService);

  /** Viene de la ruta /historial/:alumnoId (vacío para el alumno autenticado). */
  readonly alumnoId = input<string>();

  protected readonly historial = signal<Historial | null>(null);
  protected readonly error = signal(false);

  constructor() {
    effect(() => {
      const id = this.alumnoId();
      this.historial.set(null);
      this.error.set(false);
      const request = id ? this.service.historial(Number(id)) : this.service.miHistorial();
      request.subscribe({ next: (h) => this.historial.set(h), error: () => this.error.set(true) });
    });
  }
}
