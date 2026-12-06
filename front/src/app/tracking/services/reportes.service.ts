import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Dashboard } from '../../core/models/api.model';
import { toParams } from '../../shared/utils/http-params';

/** HU15 - Dashboard de indicadores. */
@Injectable({ providedIn: 'root' })
export class ReportesService {
  private readonly http = inject(HttpClient);

  dashboard(desde?: string | null, hasta?: string | null): Observable<Dashboard> {
    return this.http.get<Dashboard>(`${environment.apiUrl}/reportes/dashboard`, { params: toParams({ desde, hasta }) });
  }
}
