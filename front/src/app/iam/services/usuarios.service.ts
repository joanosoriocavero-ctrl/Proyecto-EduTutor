import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Rol } from '../../core/models/auth.model';
import { SaveUsuario, Usuario } from '../../core/models/api.model';
import { toParams } from '../../shared/utils/http-params';

/** HU02 - Gestión de usuarios (coordinador). */
@Injectable({ providedIn: 'root' })
export class UsuariosService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/usuarios`;

  listar(filtros: { rol?: Rol | null; activo?: boolean | null; q?: string | null } = {}): Observable<Usuario[]> {
    return this.http.get<Usuario[]>(this.url, { params: toParams(filtros) });
  }

  me(): Observable<Usuario> {
    return this.http.get<Usuario>(`${this.url}/me`);
  }

  crear(usuario: SaveUsuario): Observable<Usuario> {
    return this.http.post<Usuario>(this.url, usuario);
  }

  editar(id: number, usuario: SaveUsuario): Observable<Usuario> {
    return this.http.put<Usuario>(`${this.url}/${id}`, usuario);
  }

  cambiarEstado(id: number, activo: boolean): Observable<Usuario> {
    return this.http.patch<Usuario>(`${this.url}/${id}/estado`, { activo });
  }

  restablecerPassword(id: number, password: string): Observable<void> {
    return this.http.patch<void>(`${this.url}/${id}/password`, { password });
  }
}
