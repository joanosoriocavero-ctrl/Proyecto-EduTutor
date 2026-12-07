import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { Router } from '@angular/router';
import { CursosService } from '../../../academic/services/cursos.service';
import { Curso, DisponibilidadLibre, Modalidad, Reserva, TutorResumen } from '../../../core/models/api.model';
import { NotifyService } from '../../../shared/components/notify.service';
import { EtiquetaPipe, FechaPipe } from '../../../shared/components/pipes';
import { hoy } from '../../../shared/utils/fechas';
import { DisponibilidadService } from '../../services/disponibilidad.service';
import { ReservarDialog } from './reservar-dialog';

interface GrupoTutor {
  tutor: TutorResumen;
  bloques: DisponibilidadLibre[];
}

/** Agrupa los bloques libres por tutor, conservando el orden de llegada. */
export function agruparPorTutor(bloques: DisponibilidadLibre[]): GrupoTutor[] {
  const grupos = new Map<number, GrupoTutor>();
  for (const b of bloques) {
    const grupo = grupos.get(b.tutor.id) ?? { tutor: b.tutor, bloques: [] };
    grupo.bloques.push(b);
    grupos.set(b.tutor.id, grupo);
  }
  return [...grupos.values()];
}

/** Mockup M04 - Búsqueda de tutores (HU06) y confirmación de reserva (HU07). */
@Component({
  selector: 'app-buscar-tutor',
  imports: [
    ReactiveFormsModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatProgressBarModule,
    EtiquetaPipe,
    FechaPipe,
  ],
  template: `
    <div class="page-header"><h1>Buscar tutor</h1></div>

    <form class="filters" [formGroup]="form" (ngSubmit)="buscar()">
      <mat-form-field appearance="outline" style="width: 280px">
        <mat-label>Curso</mat-label>
        <mat-select formControlName="cursoId">
          @for (c of cursos(); track c.id) {
            <mat-option [value]="c.id">{{ c.codigo }} · {{ c.nombre }}</mat-option>
          }
        </mat-select>
        <mat-error>Seleccione un curso</mat-error>
      </mat-form-field>
      <mat-form-field appearance="outline">
        <mat-label>Fecha (opcional)</mat-label>
        <input matInput type="date" formControlName="fecha" [min]="hoy" />
      </mat-form-field>
      <mat-form-field appearance="outline">
        <mat-label>Modalidad</mat-label>
        <mat-select formControlName="modalidad">
          <mat-option [value]="null">Todas</mat-option>
          <mat-option value="PRESENCIAL">Presencial</mat-option>
          <mat-option value="VIRTUAL">Virtual</mat-option>
        </mat-select>
      </mat-form-field>
      <button mat-flat-button type="submit"><mat-icon>search</mat-icon> Buscar</button>
    </form>

    @if (loading()) {
      <mat-progress-bar mode="indeterminate" />
    }
    @if (buscado() && !loading()) {
      <div class="cards">
        @for (g of grupos(); track g.tutor.id) {
          <mat-card appearance="outlined">
            <mat-card-header>
              <mat-icon mat-card-avatar>person</mat-icon>
              <mat-card-title>{{ g.tutor.nombreCompleto }}</mat-card-title>
              <mat-card-subtitle>{{ g.tutor.especialidad }} · {{ g.bloques.length }} horarios libres</mat-card-subtitle>
            </mat-card-header>
            <mat-card-content>
              @for (b of g.bloques; track b.id) {
                <div class="slot">
                  <span>
                    {{ b.fecha | fecha }} · <strong>{{ b.horaInicio }} – {{ b.horaFin }}</strong>
                    <span class="muted"> · {{ b.modalidad | etiqueta }}</span>
                  </span>
                  <button mat-stroked-button (click)="reservar(b)">Reservar</button>
                </div>
              }
            </mat-card-content>
          </mat-card>
        } @empty {
          <div class="empty">No hay horarios disponibles para este curso</div>
        }
      </div>
    }
  `,
  styles: `
    .slot { display: flex; justify-content: space-between; align-items: center; gap: 8px; padding: 6px 0;
      border-bottom: 1px solid var(--mat-sys-outline-variant); }
  `,
})
export class BuscarTutor implements OnInit {
  private readonly cursosService = inject(CursosService);
  private readonly service = inject(DisponibilidadService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotifyService);
  private readonly router = inject(Router);

  protected readonly hoy = hoy();
  protected readonly cursos = signal<Curso[]>([]);
  protected readonly bloques = signal<DisponibilidadLibre[]>([]);
  protected readonly grupos = computed(() => agruparPorTutor(this.bloques()));
  protected readonly loading = signal(false);
  protected readonly buscado = signal(false);

  protected readonly form = inject(FormBuilder).group({
    cursoId: [null as number | null, Validators.required],
    fecha: [null as string | null],
    modalidad: [null as Modalidad | null],
  });

  ngOnInit(): void {
    this.cursosService.listar({ activo: true }).subscribe((cs) => this.cursos.set(cs));
  }

  protected buscar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    this.loading.set(true);
    this.service.buscar({ cursoId: v.cursoId!, fecha: v.fecha, modalidad: v.modalidad }).subscribe({
      next: (bs) => {
        this.bloques.set(bs);
        this.loading.set(false);
        this.buscado.set(true);
      },
      error: () => this.loading.set(false),
    });
  }

  protected reservar(bloque: DisponibilidadLibre): void {
    const curso = this.cursos().find((c) => c.id === this.form.controls.cursoId.value)!;
    this.dialog
      .open(ReservarDialog, { data: { bloque, curso } })
      .afterClosed()
      .subscribe((r?: Reserva) => {
        if (r) {
          this.notify.ok('Reserva registrada');
          this.router.navigate(['/reservas']);
        } else {
          this.buscar();
        }
      });
  }
}
