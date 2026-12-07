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
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 3px 10px;
      border-radius: 999px;
      font-size: 12px;
      font-weight: 500;
      white-space: nowrap;
      background: #f2f2f7;
      color: var(--app-text-2);
    }
    .chip::before { content: ''; width: 6px; height: 6px; border-radius: 50%; background: currentColor; }
    .ok { background: var(--g-green-soft); color: #137333; }
    .info { background: var(--g-blue-soft); color: #1967d2; }
    .warn { background: var(--g-yellow-soft); color: #b06000; }
    .error { background: var(--g-red-soft); color: #c5221f; }
  `,
})
export class EstadoChip {
  readonly valor = input.required<string>();
  readonly texto = computed(() => etiqueta(this.valor()));
  readonly tono = computed(() => TONOS[this.valor()] ?? '');
}
