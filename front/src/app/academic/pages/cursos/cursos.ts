import { Component, inject, OnInit, signal, viewChild } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { MatTabsModule } from '@angular/material/tabs';
import { MatTooltipModule } from '@angular/material/tooltip';
import { debounceTime } from 'rxjs';
import { Curso } from '../../../core/models/api.model';
import { EstadoChip } from '../../../shared/components/estado-chip';
import { NotifyService } from '../../../shared/components/notify.service';
import { CursosService } from '../../services/cursos.service';
import { CursoDialog } from './curso-dialog';
import { TutoresCursos } from './tutores-cursos';

/** Mockup M02 - Catálogo de cursos (HU04) y asignación de cursos a tutores (HU03). */
@Component({
  selector: 'app-cursos',
  imports: [
    ReactiveFormsModule,
    MatTabsModule,
    MatTableModule,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatTooltipModule,
    EstadoChip,
    TutoresCursos,
  ],
  template: `
    <div class="page-header">
      <h1>Cursos</h1>
      <span class="spacer"></span>
      <button mat-flat-button (click)="abrir()"><mat-icon>add</mat-icon> Registrar curso</button>
    </div>

    <mat-tab-group animationDuration="0ms" (selectedIndexChange)="$event === 1 && tutoresCursos()?.cargar()">
      <mat-tab label="Catálogo">
        <form class="filters" [formGroup]="filtros" style="margin-top: 16px">
          <mat-form-field appearance="outline">
            <mat-label>Buscar</mat-label>
            <input matInput formControlName="q" placeholder="Código o nombre" />
            <mat-icon matSuffix>search</mat-icon>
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
        <div class="table-wrap">
          <table mat-table [dataSource]="cursosFiltrados()">
            <ng-container matColumnDef="codigo">
              <th mat-header-cell *matHeaderCellDef>Código</th>
              <td mat-cell *matCellDef="let c">{{ c.codigo }}</td>
            </ng-container>
            <ng-container matColumnDef="nombre">
              <th mat-header-cell *matHeaderCellDef>Nombre</th>
              <td mat-cell *matCellDef="let c">
                {{ c.nombre }}
                @if (c.descripcion) {
                  <br /><span class="muted">{{ c.descripcion }}</span>
                }
              </td>
            </ng-container>
            <ng-container matColumnDef="estado">
              <th mat-header-cell *matHeaderCellDef>Estado</th>
              <td mat-cell *matCellDef="let c"><app-estado [valor]="c.activo ? 'ACTIVO' : 'INACTIVO'" /></td>
            </ng-container>
            <ng-container matColumnDef="acciones">
              <th mat-header-cell *matHeaderCellDef></th>
              <td mat-cell *matCellDef="let c">
                <button mat-icon-button (click)="abrir(c)" matTooltip="Editar"><mat-icon>edit</mat-icon></button>
                <button mat-icon-button (click)="cambiarEstado(c)" [matTooltip]="c.activo ? 'Desactivar' : 'Activar'">
                  <mat-icon>{{ c.activo ? 'toggle_on' : 'toggle_off' }}</mat-icon>
                </button>
              </td>
            </ng-container>
            <tr mat-header-row *matHeaderRowDef="columnas"></tr>
            <tr mat-row *matRowDef="let row; columns: columnas"></tr>
          </table>
          @if (cursosFiltrados().length === 0) {
            <div class="empty">No hay cursos con esos filtros</div>
          }
        </div>
      </mat-tab>
      <mat-tab label="Tutores y cursos">
        <div style="margin-top: 16px">
          <app-tutores-cursos [cursos]="todos()" />
        </div>
      </mat-tab>
    </mat-tab-group>
  `,
})
export class Cursos implements OnInit {
  private readonly service = inject(CursosService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotifyService);
  protected readonly tutoresCursos = viewChild(TutoresCursos);

  protected readonly columnas = ['codigo', 'nombre', 'estado', 'acciones'];
  /** Catálogo completo (lo usa también la pestaña de asignación). */
  protected readonly todos = signal<Curso[]>([]);
  protected readonly cursosFiltrados = signal<Curso[]>([]);
  protected readonly filtros = inject(FormBuilder).group({ q: [''], activo: [null as boolean | null] });

  ngOnInit(): void {
    this.cargar();
    this.filtros.valueChanges.pipe(debounceTime(300)).subscribe(() => this.cargarFiltrados());
  }

  protected cargar(): void {
    this.service.listar().subscribe((cs) => this.todos.set(cs));
    this.cargarFiltrados();
  }

  private cargarFiltrados(): void {
    this.service.listar(this.filtros.getRawValue()).subscribe((cs) => this.cursosFiltrados.set(cs));
  }

  protected abrir(curso?: Curso): void {
    this.dialog
      .open(CursoDialog, { data: curso ?? null })
      .afterClosed()
      .subscribe((c?: Curso) => {
        if (c) {
          this.notify.ok(curso ? 'Curso actualizado' : 'Curso registrado');
          this.cargar();
        }
      });
  }

  protected cambiarEstado(curso: Curso): void {
    this.service.cambiarEstado(curso.id, !curso.activo).subscribe(() => {
      this.notify.ok(curso.activo ? 'Curso desactivado' : 'Curso activado');
      this.cargar();
    });
  }
}
