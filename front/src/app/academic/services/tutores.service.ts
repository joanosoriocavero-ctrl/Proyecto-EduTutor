import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Tutor } from '../../core/models/api.model';
import { toParams } from '../../shared/utils/http-params';

/** HU03 - Tutores y asignación de cursos. */
@Injectable({ providedIn: 'root' })
export class TutoresService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/tutores`;

  listar(filtros: { cursoId?: number | null; soloActivos?: boolean } = {}): Observable<Tutor[]> {
    return this.http.get<Tutor[]>(this.url, { params: toParams(filtros) });
  }

  asignarCurso(tutorId: number, cursoId: number): Observable<Tutor> {
    return this.http.post<Tutor>(`${this.url}/${tutorId}/cursos/${cursoId}`, null);
  }

  retirarCurso(tutorId: number, cursoId: number): Observable<Tutor> {
    return this.http.delete<Tutor>(`${this.url}/${tutorId}/cursos/${cursoId}`);
  }
}
