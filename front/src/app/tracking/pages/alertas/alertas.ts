import { DatePipe } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { MatTabsModule } from '@angular/material/tabs';
import { MatTooltipModule } from '@angular/material/tooltip';
import { RouterLink } from '@angular/router';
import { AlertaRiesgo, AlumnoEnRiesgo, AlumnoResumen, EstadoAlerta } from '../../../core/models/api.model';
import { AuthService } from '../../../core/services/auth.service';
import { EstadoChip } from '../../../shared/components/estado-chip';
import { NotifyService } from '../../../shared/components/notify.service';
import { EtiquetaPipe } from '../../../shared/components/pipes';
import { AlertasService } from '../../services/alertas.service';
import { AlertaDialog, MOTIVOS } from './alerta-dialog';

/** Estados a los que puede pasar una alerta (una cerrada no se reabre). */
export function siguientesEstados(estado: EstadoAlerta): EstadoAlerta[] {
  if (estado === 'ABIERTA') return ['EN_SEGUIMIENTO', 'CERRADA'];
  if (estado === 'EN_SEGUIMIENTO') return ['CERRADA'];
  return [];
}

/** Mockup M08 - Alumnos en riesgo académico (HU13, HU14). */
@Component({
  selector: 'app-alertas',
  imports: [
    ReactiveFormsModule,
    DatePipe,
    RouterLink,
    MatTabsModule,
    MatCardModule,
    MatTableModule,
    MatPaginatorModule,
    MatButtonModule,
    MatIconModule,
    MatMenuModule,
    MatFormFieldModule,
    MatSelectModule,
    MatTooltipModule,
    EstadoChip,
    EtiquetaPipe,
  ],
  template: `
    <div class="page-header">
      <h1>Alumnos en riesgo</h1>
      <span class="spacer"></span>
      <button mat-flat-button (click)="registrar()"><mat-icon>add_alert</mat-icon> Registrar alerta</button>
    </div>

    <mat-tab-group animationDuration="0ms">
      <mat-tab [label]="'En riesgo (' + enRiesgo().length + ')'">
        <div class="cards" style="margin-top: 16px">
          @for (r of enRiesgo(); track r.alumno.id) {
            <mat-card appearance="outlined">
              <mat-card-header>
                <mat-icon mat-card-avatar class="warn">warning</mat-icon>
                <mat-card-title>{{ r.alumno.nombreCompleto }}</mat-card-title>
                <mat-card-subtitle>{{ r.alumno.codigo }} · {{ r.alumno.carrera }} · ciclo {{ r.alumno.ciclo }}</mat-card-subtitle>
              </mat-card-header>
              <mat-card-content>
                @for (a of r.alertas; track a.id) {
                  <div class="alerta">
                    <span>{{ a.motivo | etiqueta }} <span class="muted">· {{ a.origen | etiqueta }}</span></span>
                    <app-estado [valor]="a.estado" />
                  </div>
                }
              </mat-card-content>
              <mat-card-actions>
                <a mat-button [routerLink]="['/historial', r.alumno.id]"><mat-icon>history</mat-icon> Historial</a>
                <button mat-button (click)="registrar(r.alumno)"><mat-icon>add_alert</mat-icon> Alerta</button>
              </mat-card-actions>
            </mat-card>
          } @empty {
            <div class="empty">No hay alumnos en riesgo</div>
          }
        </div>
      </mat-tab>

      <mat-tab label="Todas las alertas">
        <form class="filters" [formGroup]="filtros" style="margin-top: 16px">
          <mat-form-field appearance="outline">
            <mat-label>Estado</mat-label>
            <mat-select formControlName="estado">
              <mat-option [value]="null">Todos</mat-option>
              <mat-option value="ABIERTA">Abierta</mat-option>
              <mat-option value="EN_SEGUIMIENTO">En seguimiento</mat-option>
              <mat-option value="CERRADA">Cerrada</mat-option>
            </mat-select>
          </mat-form-field>
          <mat-form-field appearance="outline">
            <mat-label>Motivo</mat-label>
            <mat-select formControlName="motivo">
              <mat-option [value]="null">Todos</mat-option>
              @for (m of motivos; track m) {
                <mat-option [value]="m">{{ m | etiqueta }}</mat-option>
              }
            </mat-select>
          </mat-form-field>
        </form>
        <div class="table-wrap">
          <table mat-table [dataSource]="alertas()">
            <ng-container matColumnDef="alumno">
              <th mat-header-cell *matHeaderCellDef>Alumno</th>
              <td mat-cell *matCellDef="let a">
                {{ a.alumno.nombreCompleto }}<br /><span class="muted">{{ a.alumno.codigo }}</span>
              </td>
            </ng-container>
            <ng-container matColumnDef="motivo">
              <th mat-header-cell *matHeaderCellDef>Motivo</th>
              <td mat-cell *matCellDef="let a">
                {{ a.motivo | etiqueta }} <span class="muted">· {{ a.origen | etiqueta }}</span>
                @if (a.descripcion) {
                  <br /><span class="muted">{{ a.descripcion }}</span>
                }
              </td>
            </ng-container>
            <ng-container matColumnDef="fecha">
              <th mat-header-cell *matHeaderCellDef>Registrada</th>
              <td mat-cell *matCellDef="let a">{{ a.createdAt | date: 'dd/MM/yyyy' }}</td>
            </ng-container>
            <ng-container matColumnDef="estado">
              <th mat-header-cell *matHeaderCellDef>Estado</th>
              <td mat-cell *matCellDef="let a"><app-estado [valor]="a.estado" /></td>
            </ng-container>
            <ng-container matColumnDef="acciones">
              <th mat-header-cell *matHeaderCellDef></th>
              <td mat-cell *matCellDef="let a">
                @if (esCoordinador && siguientes(a.estado).length) {
                  <button mat-icon-button [matMenuTriggerFor]="menu" matTooltip="Cambiar estado"><mat-icon>sync_alt</mat-icon></button>
                  <mat-menu #menu="matMenu">
                    @for (e of siguientes(a.estado); track e) {
                      <button mat-menu-item (click)="cambiarEstado(a, e)">Pasar a {{ e | etiqueta }}</button>
                    }
                  </mat-menu>
                }
              </td>
            </ng-container>
            <tr mat-header-row *matHeaderRowDef="columnas"></tr>
            <tr mat-row *matRowDef="let row; columns: columnas"></tr>
          </table>
          @if (alertas().length === 0) {
            <div class="empty">No hay alertas con esos filtros</div>
          }
          <mat-paginator [length]="total()" [pageIndex]="page()" [pageSize]="size()" [pageSizeOptions]="[10, 20, 50]" (page)="paginar($event)" />
        </div>
      </mat-tab>
    </mat-tab-group>
  `,
  styles: `
    .warn { color: var(--mat-sys-error); }
    .alerta { display: flex; justify-content: space-between; align-items: center; padding: 4px 0; }
  `,
})
export class Alertas implements OnInit {
  private readonly service = inject(AlertasService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotifyService);

  protected readonly esCoordinador = inject(AuthService).hasRole('COORDINADOR');
  protected readonly motivos = MOTIVOS;
  protected readonly siguientes = siguientesEstados;
  protected readonly columnas = ['alumno', 'motivo', 'fecha', 'estado', 'acciones'];
  protected readonly enRiesgo = signal<AlumnoEnRiesgo[]>([]);
  protected readonly alertas = signal<AlertaRiesgo[]>([]);
  protected readonly total = signal(0);
  protected readonly page = signal(0);
  protected readonly size = signal(10);
  protected readonly filtros = inject(FormBuilder).group({
    estado: [null as EstadoAlerta | null],
    motivo: [null as string | null],
  });

  ngOnInit(): void {
    this.cargar();
    this.filtros.valueChanges.subscribe(() => {
      this.page.set(0);
      this.cargarAlertas();
    });
  }

  protected cargar(): void {
    this.service.alumnosEnRiesgo().subscribe((rs) => this.enRiesgo.set(rs));
    this.cargarAlertas();
  }

  private cargarAlertas(): void {
    this.service.listar({ ...this.filtros.getRawValue(), page: this.page(), size: this.size() }).subscribe((p) => {
      this.alertas.set(p.content);
      this.total.set(p.totalElements);
    });
  }

  protected paginar(e: PageEvent): void {
    this.page.set(e.pageIndex);
    this.size.set(e.pageSize);
    this.cargarAlertas();
  }

  protected registrar(alumno?: AlumnoResumen): void {
    this.dialog
      .open(AlertaDialog, { data: alumno ?? null })
      .afterClosed()
      .subscribe((a?: AlertaRiesgo) => {
        if (a) {
          this.notify.ok('Alerta registrada');
          this.cargar();
        }
      });
  }

  protected cambiarEstado(alerta: AlertaRiesgo, estado: EstadoAlerta): void {
    this.service.cambiarEstado(alerta.id, estado).subscribe(() => {
      this.notify.ok('Estado actualizado');
      this.cargar();
    });
  }
}
