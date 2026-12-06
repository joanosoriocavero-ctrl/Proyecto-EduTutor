import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Curso, SaveCurso, Tutor } from '../../core/models/api.model';
import { toParams } from '../../shared/utils/http-params';

/** HU04 - Catálogo de cursos. */
@Injectable({ providedIn: 'root' })
export class CursosService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/cursos`;

  listar(filtros: { activo?: boolean | null; q?: string | null } = {}): Observable<Curso[]> {
    return this.http.get<Curso[]>(this.url, { params: toParams(filtros) });
  }

  crear(curso: SaveCurso): Observable<Curso> {
    return this.http.post<Curso>(this.url, curso);
  }

  editar(id: number, curso: SaveCurso): Observable<Curso> {
    return this.http.put<Curso>(`${this.url}/${id}`, curso);
  }

  cambiarEstado(id: number, activo: boolean): Observable<Curso> {
    return this.http.patch<Curso>(`${this.url}/${id}/estado`, { activo });
  }

  tutores(id: number): Observable<Tutor[]> {
    return this.http.get<Tutor[]>(`${this.url}/${id}/tutores`);
  }
}
