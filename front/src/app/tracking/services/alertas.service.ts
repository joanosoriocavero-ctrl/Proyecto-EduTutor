import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AlertaRiesgo, AlumnoEnRiesgo, CrearAlerta, EstadoAlerta, Pagina } from '../../core/models/api.model';
import { toParams } from '../../shared/utils/http-params';

/** HU13 y HU14 - Alertas de riesgo académico. */
@Injectable({ providedIn: 'root' })
export class AlertasService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/alertas`;

  crear(alerta: CrearAlerta): Observable<AlertaRiesgo> {
    return this.http.post<AlertaRiesgo>(this.url, alerta);
  }

  listar(filtros: {
    estado?: EstadoAlerta | null;
    motivo?: string | null;
    alumnoId?: number | null;
    page?: number;
    size?: number;
  }): Observable<Pagina<AlertaRiesgo>> {
    return this.http.get<Pagina<AlertaRiesgo>>(this.url, { params: toParams(filtros) });
  }

  alumnosEnRiesgo(): Observable<AlumnoEnRiesgo[]> {
    return this.http.get<AlumnoEnRiesgo[]>(`${this.url}/alumnos-en-riesgo`);
  }

  cambiarEstado(id: number, estado: EstadoAlerta): Observable<AlertaRiesgo> {
    return this.http.patch<AlertaRiesgo>(`${this.url}/${id}/estado`, { estado });
  }
}
