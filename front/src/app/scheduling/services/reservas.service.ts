import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { EstadoSesion, Reserva, ReservarSesion } from '../../core/models/api.model';
import { toParams } from '../../shared/utils/http-params';

/** HU07 y HU08 - Reservas del alumno. */
@Injectable({ providedIn: 'root' })
export class ReservasService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/reservas`;

  reservar(reserva: ReservarSesion): Observable<Reserva> {
    return this.http.post<Reserva>(this.url, reserva);
  }

  mias(estado?: EstadoSesion | null): Observable<Reserva[]> {
    return this.http.get<Reserva[]>(`${this.url}/mias`, { params: toParams({ estado }) });
  }

  cancelar(id: number): Observable<Reserva> {
    return this.http.patch<Reserva>(`${this.url}/${id}/cancelar`, null);
  }

  reprogramar(id: number, disponibilidadId: number): Observable<Reserva> {
    return this.http.patch<Reserva>(`${this.url}/${id}/reprogramar`, { disponibilidadId });
  }
}
