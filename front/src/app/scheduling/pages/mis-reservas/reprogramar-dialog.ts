import { Component, inject, OnInit, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatListModule } from '@angular/material/list';
import { DisponibilidadLibre, Reserva } from '../../../core/models/api.model';
import { EtiquetaPipe, FechaPipe } from '../../../shared/components/pipes';
import { DisponibilidadService } from '../../services/disponibilidad.service';
import { ReservasService } from '../../services/reservas.service';

/** HU08 - Reprogramar a otro bloque libre del mismo tutor. */
@Component({
  selector: 'app-reprogramar-dialog',
  imports: [MatDialogModule, MatButtonModule, MatListModule, EtiquetaPipe, FechaPipe],
  template: `
    <h2 mat-dialog-title>Reprogramar reserva</h2>
    <mat-dialog-content class="dialog-form">
      <p>
        {{ reserva.curso.nombre }} con {{ reserva.tutor.nombreCompleto }}<br />
        <span class="muted">Actual: {{ reserva.fecha | fecha }}, {{ reserva.horaInicio }} – {{ reserva.horaFin }}</span>
      </p>
      @if (cargando()) {
        <p class="muted">Buscando horarios…</p>
      } @else {
        <mat-selection-list [multiple]="false" (selectionChange)="elegido.set($event.options[0].value)">
          @for (b of bloques(); track b.id) {
            <mat-list-option [value]="b.id">
              {{ b.fecha | fecha }} · {{ b.horaInicio }} – {{ b.horaFin }} · {{ b.modalidad | etiqueta }}
            </mat-list-option>
          } @empty {
            <p class="muted">El tutor no tiene otros horarios libres para este curso.</p>
          }
        </mat-selection-list>
      }
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close>Cancelar</button>
      <button mat-flat-button (click)="confirmar()" [disabled]="!elegido() || saving()">Reprogramar</button>
    </mat-dialog-actions>
  `,
})
export class ReprogramarDialog implements OnInit {
  private readonly disponibilidad = inject(DisponibilidadService);
  private readonly reservas = inject(ReservasService);
  private readonly ref = inject(MatDialogRef<ReprogramarDialog, Reserva>);
  protected readonly reserva = inject<Reserva>(MAT_DIALOG_DATA);
  protected readonly bloques = signal<DisponibilidadLibre[]>([]);
  protected readonly cargando = signal(true);
  protected readonly elegido = signal<number | null>(null);
  protected readonly saving = signal(false);

  ngOnInit(): void {
    this.disponibilidad.buscar({ cursoId: this.reserva.curso.id, tutorId: this.reserva.tutor.id }).subscribe({
      next: (bs) => {
        this.bloques.set(bs);
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });
  }

  protected confirmar(): void {
    this.saving.set(true);
    this.reservas.reprogramar(this.reserva.id, this.elegido()!).subscribe({
      next: (r) => this.ref.close(r),
      error: () => this.saving.set(false),
    });
  }
}
