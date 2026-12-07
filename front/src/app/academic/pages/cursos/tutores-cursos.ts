import { Component, computed, inject, input, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Curso, Tutor } from '../../../core/models/api.model';
import { NotifyService } from '../../../shared/components/notify.service';
import { TutoresService } from '../../services/tutores.service';

/** HU03 - Asignar o retirar cursos a cada tutor. */
@Component({
  selector: 'app-tutores-cursos',
  imports: [FormsModule, MatCardModule, MatChipsModule, MatIconModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatSelectModule],
  template: `
    <div class="filters">
      <mat-form-field appearance="outline">
        <mat-label>Buscar tutor</mat-label>
        <input matInput [ngModel]="filtro()" (ngModelChange)="filtro.set($event)" />
        <mat-icon matSuffix>search</mat-icon>
      </mat-form-field>
    </div>
    <div class="cards">
      @for (t of tutoresFiltrados(); track t.id) {
        <mat-card appearance="outlined">
          <mat-card-header>
            <mat-card-title>{{ t.nombreCompleto }}</mat-card-title>
            <mat-card-subtitle>{{ t.especialidad }} · {{ t.maxHorasSemana }} h/sem{{ t.activo ? '' : ' · inactivo' }}</mat-card-subtitle>
          </mat-card-header>
          <mat-card-content>
            <mat-chip-set aria-label="Cursos asignados">
              @for (c of t.cursos; track c.id) {
                <mat-chip (removed)="retirar(t, c.id)">
                  {{ c.codigo }} · {{ c.nombre }}
                  <button matChipRemove [attr.aria-label]="'Retirar ' + c.nombre"><mat-icon>cancel</mat-icon></button>
                </mat-chip>
              } @empty {
                <span class="muted">Sin cursos asignados</span>
              }
            </mat-chip-set>
            <mat-form-field appearance="outline" class="full-width" subscriptSizing="dynamic" style="margin-top: 12px">
              <mat-label>Asignar curso</mat-label>
              <mat-select (selectionChange)="asignar(t, $event.value); $event.source.value = null" [disabled]="!t.activo">
                @for (c of disponiblesPara(t); track c.id) {
                  <mat-option [value]="c.id">{{ c.codigo }} · {{ c.nombre }}</mat-option>
                } @empty {
                  <mat-option disabled>No hay más cursos activos</mat-option>
                }
              </mat-select>
            </mat-form-field>
          </mat-card-content>
        </mat-card>
      } @empty {
        <div class="empty">No hay tutores registrados</div>
      }
    </div>
  `,
})
export class TutoresCursos implements OnInit {
  private readonly service = inject(TutoresService);
  private readonly notify = inject(NotifyService);

  /** Catálogo de cursos que provee la página padre. */
  readonly cursos = input.required<Curso[]>();

  protected readonly tutores = signal<Tutor[]>([]);
  protected readonly filtro = signal('');
  protected readonly tutoresFiltrados = computed(() => {
    const q = this.filtro().trim().toLowerCase();
    return this.tutores().filter((t) => !q || t.nombreCompleto.toLowerCase().includes(q) || t.especialidad.toLowerCase().includes(q));
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.service.listar({ soloActivos: false }).subscribe((ts) => this.tutores.set(ts));
  }

  protected disponiblesPara(tutor: Tutor): Curso[] {
    const asignados = new Set(tutor.cursos.map((c) => c.id));
    return this.cursos().filter((c) => c.activo && !asignados.has(c.id));
  }

  protected asignar(tutor: Tutor, cursoId: number | null): void {
    if (cursoId == null) return;
    this.service.asignarCurso(tutor.id, cursoId).subscribe((t) => {
      this.reemplazar(t);
      this.notify.ok('Curso asignado');
    });
  }

  protected retirar(tutor: Tutor, cursoId: number): void {
    this.service.retirarCurso(tutor.id, cursoId).subscribe((t) => {
      this.reemplazar(t);
      this.notify.ok('Curso retirado');
    });
  }

  private reemplazar(tutor: Tutor): void {
    this.tutores.update((ts) => ts.map((t) => (t.id === tutor.id ? tutor : t)));
  }
}
