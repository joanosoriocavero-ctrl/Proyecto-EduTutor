import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Disponibilidad, Modalidad } from '../../../core/models/api.model';
import { EstadoChip } from '../../../shared/components/estado-chip';
import { NotifyService } from '../../../shared/components/notify.service';
import { EtiquetaPipe, FechaPipe } from '../../../shared/components/pipes';
import { hoy, inicioSemana, minutosEntre, sumarDias } from '../../../shared/utils/fechas';
import { DisponibilidadService } from '../../services/disponibilidad.service';

export const DURACION_MIN = 30;
export const DURACION_MAX = 120;

/** Valida duración de 30 a 120 min y horario de 07:00 a 22:00 (mismas reglas que el backend). */
export function bloqueValidator(group: AbstractControl): ValidationErrors | null {
  const inicio = group.get('horaInicio')?.value as string;
  const fin = group.get('horaFin')?.value as string;
  if (!inicio || !fin) return null;
  if (inicio < '07:00' || fin > '22:00') return { fueraDeHorario: true };
  const minutos = minutosEntre(inicio, fin);
  if (minutos < DURACION_MIN || minutos > DURACION_MAX) return { duracion: true };
  return null;
}

/** Mockup M03 - Registro de disponibilidad del tutor (HU05). */
@Component({
  selector: 'app-disponibilidad',
  imports: [
    ReactiveFormsModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatButtonToggleModule,
    MatIconModule,
    MatTooltipModule,
    EstadoChip,
    EtiquetaPipe,
    FechaPipe,
  ],
  template: `
    <div class="page-header"><h1>Mi disponibilidad</h1></div>

    <mat-card appearance="outlined" style="margin-bottom: 16px">
      <mat-card-header><mat-card-title>Publicar bloque</mat-card-title></mat-card-header>
      <mat-card-content>
        <form [formGroup]="form" (ngSubmit)="registrar()" class="filters" style="margin-top: 12px">
          <mat-form-field>
            <mat-label>Fecha</mat-label>
            <input matInput type="date" formControlName="fecha" [min]="hoy" />
          </mat-form-field>
          <mat-form-field>
            <mat-label>Inicio</mat-label>
            <input matInput type="time" formControlName="horaInicio" min="07:00" max="22:00" step="900" />
          </mat-form-field>
          <mat-form-field>
            <mat-label>Fin</mat-label>
            <input matInput type="time" formControlName="horaFin" min="07:00" max="22:00" step="900" />
          </mat-form-field>
          <mat-button-toggle-group formControlName="modalidad" aria-label="Modalidad">
            <mat-button-toggle value="PRESENCIAL">Presencial</mat-button-toggle>
            <mat-button-toggle value="VIRTUAL">Virtual</mat-button-toggle>
          </mat-button-toggle-group>
          <button mat-flat-button type="submit" [disabled]="saving()"><mat-icon>add</mat-icon> Publicar</button>
        </form>
        @if (form.hasError('duracion')) {
          <p class="error">El bloque debe durar entre 30 y 120 minutos.</p>
        } @else if (form.hasError('fueraDeHorario')) {
          <p class="error">El bloque debe estar entre las 07:00 y las 22:00.</p>
        }
      </mat-card-content>
    </mat-card>

    <div class="page-header">
      <button mat-icon-button (click)="moverSemana(-7)" aria-label="Semana anterior"><mat-icon>chevron_left</mat-icon></button>
      <strong>Semana del {{ semana() | fecha }} al {{ finSemana() | fecha }}</strong>
      <button mat-icon-button (click)="moverSemana(7)" aria-label="Semana siguiente"><mat-icon>chevron_right</mat-icon></button>
      <span class="spacer"></span>
      <span class="muted">{{ bloques().length }} bloques · {{ horasSemana() }} h publicadas</span>
    </div>

    <div class="week">
      @for (dia of dias(); track dia.fecha) {
        <div class="day">
          <div class="day-title">{{ dia.fecha | fecha }}</div>
          @for (b of dia.bloques; track b.id) {
            <div class="slot">
              <div>
                <strong>{{ b.horaInicio }} – {{ b.horaFin }}</strong><br />
                <span class="muted">{{ b.modalidad | etiqueta }}</span>
              </div>
              <div class="slot-actions">
                <app-estado [valor]="b.estado" />
                @if (b.estado === 'LIBRE') {
                  <button mat-icon-button (click)="eliminar(b)" matTooltip="Eliminar bloque"><mat-icon>delete</mat-icon></button>
                }
              </div>
            </div>
          } @empty {
            <span class="muted">—</span>
          }
        </div>
      }
    </div>
  `,
  styles: `
    .error { color: var(--mat-sys-error); margin: 0; }
    .week { display: grid; grid-template-columns: repeat(auto-fit, minmax(160px, 1fr)); gap: 8px; }
    .day { border: 1px solid var(--mat-sys-outline-variant); border-radius: 8px; padding: 8px; min-height: 80px; }
    .day-title { font: var(--mat-sys-title-small); margin-bottom: 8px; text-transform: capitalize; }
    .slot { display: flex; justify-content: space-between; align-items: center; gap: 4px; padding: 6px; margin-bottom: 6px;
      border-radius: 6px; background: var(--mat-sys-surface-container); }
    .slot-actions { display: flex; flex-direction: column; align-items: flex-end; }
  `,
})
export class DisponibilidadPage implements OnInit {
  private readonly service = inject(DisponibilidadService);
  private readonly notify = inject(NotifyService);

  protected readonly hoy = hoy();
  protected readonly saving = signal(false);
  protected readonly semana = signal(inicioSemana(hoy()));
  protected readonly finSemana = computed(() => sumarDias(this.semana(), 6));
  protected readonly bloques = signal<Disponibilidad[]>([]);
  protected readonly horasSemana = computed(
    () => Math.round((this.bloques().reduce((acc, b) => acc + b.duracionMinutos, 0) / 60) * 10) / 10,
  );
  protected readonly dias = computed(() =>
    Array.from({ length: 7 }, (_, i) => {
      const fecha = sumarDias(this.semana(), i);
      return { fecha, bloques: this.bloques().filter((b) => b.fecha === fecha) };
    }),
  );

  protected readonly form = inject(FormBuilder).nonNullable.group(
    {
      fecha: [sumarDias(hoy(), 1), Validators.required],
      horaInicio: ['09:00', Validators.required],
      horaFin: ['10:00', Validators.required],
      modalidad: ['VIRTUAL' as Modalidad, Validators.required],
    },
    { validators: bloqueValidator },
  );

  ngOnInit(): void {
    this.cargar();
  }

  protected moverSemana(dias: number): void {
    this.semana.set(sumarDias(this.semana(), dias));
    this.cargar();
  }

  protected cargar(): void {
    this.service.mias(this.semana(), this.finSemana()).subscribe((bs) => this.bloques.set(bs));
  }

  protected registrar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    const bloque = this.form.getRawValue();
    this.service.registrar(bloque).subscribe({
      next: (b) => {
        this.saving.set(false);
        this.notify.ok('Bloque publicado');
        this.semana.set(inicioSemana(b.fecha));
        this.cargar();
      },
      error: () => this.saving.set(false),
    });
  }

  protected eliminar(bloque: Disponibilidad): void {
    this.service.eliminar(bloque.id).subscribe(() => {
      this.notify.ok('Bloque eliminado');
      this.cargar();
    });
  }
}
