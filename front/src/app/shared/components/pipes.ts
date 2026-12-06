import { Pipe, PipeTransform } from '@angular/core';
import { etiqueta } from '../utils/etiquetas';
import { formatFecha } from '../utils/fechas';

/** {{ 'CANCELADA_TARDIA' | etiqueta }} -> "Cancelada tarde" */
@Pipe({ name: 'etiqueta' })
export class EtiquetaPipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    return etiqueta(value);
  }
}

/** {{ '2026-12-07' | fecha }} -> "lun 07/12/2026" */
@Pipe({ name: 'fecha' })
export class FechaPipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    return formatFecha(value);
  }
}
