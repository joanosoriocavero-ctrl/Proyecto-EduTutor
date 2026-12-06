import { Component, computed, input } from '@angular/core';
import { etiqueta } from '../utils/etiquetas';

const TONOS: Record<string, string> = {
  LIBRE: 'ok',
  RESERVADA: 'info',
  RESERVADO: 'info',
  REALIZADA: 'ok',
  ASISTIO: 'ok',
  ACTIVO: 'ok',
  CERRADA: 'muted',
  CANCELADA: 'muted',
  BLOQUEADO: 'muted',
  INACTIVO: 'muted',
  TARDANZA: 'warn',
  EN_SEGUIMIENTO: 'warn',
  CANCELADA_TARDIA: 'warn',
  NO_ASISTIO: 'error',
  ABIERTA: 'error',
};

/** Etiqueta de color para estados (sesión, bloque, alerta, asistencia). */
@Component({
  selector: 'app-estado',
  template: `<span class="chip" [class]="'chip ' + tono()">{{ texto() }}</span>`,
  styles: `
    .chip {
      display: inline-block;
      padding: 2px 10px;
      border-radius: 12px;
      font: var(--mat-sys-label-medium);
      white-space: nowrap;
      background: var(--mat-sys-surface-container-high);
    }
    .ok { background: #dcf5e3; color: #11602b; }
    .info { background: #dbe9ff; color: #0b4a9b; }
    .warn { background: #fff0cc; color: #7a5300; }
    .error { background: #fde0de; color: #a01b12; }
    .muted { color: var(--mat-sys-on-surface-variant); }
  `,
})
export class EstadoChip {
  readonly valor = input.required<string>();
  readonly texto = computed(() => etiqueta(this.valor()));
  readonly tono = computed(() => TONOS[this.valor()] ?? '');
}
