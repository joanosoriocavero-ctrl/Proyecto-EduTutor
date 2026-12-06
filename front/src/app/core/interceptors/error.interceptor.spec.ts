import { HttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { MatSnackBar } from '@angular/material/snack-bar';
import { API, httpMock, testProviders } from '../../testing/test-helpers';
import { silentErrors } from './error.interceptor';

describe('ErrorInterceptor', () => {
  let open: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    open = vi.fn();
    TestBed.configureTestingModule({ providers: [...testProviders(), { provide: MatSnackBar, useValue: { open } }] });
  });

  it('muestra el mensaje de la API', () => {
    TestBed.inject(HttpClient).get(`${API}/x`).subscribe({ error: () => undefined });
    httpMock().expectOne(`${API}/x`).flush({ message: 'Límite de 3 reservas semanales' }, { status: 422, statusText: 'x' });
    expect(open).toHaveBeenCalledWith('Límite de 3 reservas semanales', 'Cerrar', expect.anything());
  });

  it('no muestra nada si la petición maneja su propio error', () => {
    TestBed.inject(HttpClient).get(`${API}/x`, { context: silentErrors() }).subscribe({ error: () => undefined });
    httpMock().expectOne(`${API}/x`).flush({}, { status: 404, statusText: 'x' });
    expect(open).not.toHaveBeenCalled();
  });
});
