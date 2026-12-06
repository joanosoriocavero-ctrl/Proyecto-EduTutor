import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { catchError, Observable, of } from 'rxjs';
import { environment } from '../../../environments/environment';
import { silentErrors } from '../../core/interceptors/error.interceptor';
import { Evaluacion, RegistrarEvaluacion } from '../../core/models/api.model';

/** HU16 - Evaluación de la sesión por el alumno. */
@Injectable({ providedIn: 'root' })
export class EvaluacionesService {
  private readonly http = inject(HttpClient);

  /** Evaluación de la sesión o null si aún no se evalúa (el 404 no se muestra al usuario). */
  obtener(sesionId: number): Observable<Evaluacion | null> {
    return this.http
      .get<Evaluacion>(`${environment.apiUrl}/sesiones/${sesionId}/evaluacion`, { context: silentErrors() })
      .pipe(catchError(() => of(null)));
  }

  evaluar(sesionId: number, evaluacion: RegistrarEvaluacion): Observable<Evaluacion> {
    return this.http.post<Evaluacion>(`${environment.apiUrl}/sesiones/${sesionId}/evaluacion`, evaluacion);
  }
}
