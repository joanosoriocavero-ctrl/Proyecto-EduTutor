import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Disponibilidad, DisponibilidadLibre, Modalidad, RegistrarDisponibilidad } from '../../core/models/api.model';
import { toParams } from '../../shared/utils/http-params';

/** HU05 (tutor) y HU06 (alumno). */
@Injectable({ providedIn: 'root' })
export class DisponibilidadService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/disponibilidades`;

  registrar(bloque: RegistrarDisponibilidad): Observable<Disponibilidad> {
    return this.http.post<Disponibilidad>(this.url, bloque);
  }

  mias(desde?: string | null, hasta?: string | null): Observable<Disponibilidad[]> {
    return this.http.get<Disponibilidad[]>(`${this.url}/mias`, { params: toParams({ desde, hasta }) });
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }

  buscar(filtros: {
    cursoId: number;
    fecha?: string | null;
    modalidad?: Modalidad | null;
    tutorId?: number | null;
  }): Observable<DisponibilidadLibre[]> {
    return this.http.get<DisponibilidadLibre[]>(this.url, { params: toParams(filtros) });
  }
}
