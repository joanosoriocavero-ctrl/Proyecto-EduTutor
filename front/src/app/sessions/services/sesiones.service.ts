import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  Asistencia,
  EstadoAsistencia,
  Historial,
  Observacion,
  RegistrarObservacion,
  SesionAgenda,
} from '../../core/models/api.model';
import { toParams } from '../../shared/utils/http-params';

/** HU09-HU12 - Agenda, asistencia, observaciones e historial. */
@Injectable({ providedIn: 'root' })
export class SesionesService {
  private readonly http = inject(HttpClient);
  private readonly api = environment.apiUrl;

  agenda(desde?: string | null, hasta?: string | null, estado?: string | null): Observable<SesionAgenda[]> {
    return this.http.get<SesionAgenda[]>(`${this.api}/agenda`, { params: toParams({ desde, hasta, estado }) });
  }

  registrarAsistencia(sesionId: number, estado: EstadoAsistencia): Observable<Asistencia> {
    return this.http.post<Asistencia>(`${this.api}/sesiones/${sesionId}/asistencia`, { estado });
  }

  observaciones(sesionId: number): Observable<Observacion[]> {
    return this.http.get<Observacion[]>(`${this.api}/sesiones/${sesionId}/observaciones`);
  }

  registrarObservacion(sesionId: number, observacion: RegistrarObservacion): Observable<Observacion> {
    return this.http.post<Observacion>(`${this.api}/sesiones/${sesionId}/observaciones`, observacion);
  }

  miHistorial(): Observable<Historial> {
    return this.http.get<Historial>(`${this.api}/alumnos/me/historial`);
  }

  historial(alumnoId: number): Observable<Historial> {
    return this.http.get<Historial>(`${this.api}/alumnos/${alumnoId}/historial`);
  }
}
