import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { EnvironmentProviders, Provider } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { environment } from '../../environments/environment';
import { AuthenticatedUser, Rol } from '../core/models/auth.model';
import { errorInterceptor } from '../core/interceptors/error.interceptor';

export const API = environment.apiUrl;

/** Proveedores comunes: HttpClient de pruebas (con el ErrorInterceptor) y router vacío. */
export function testProviders(): (Provider | EnvironmentProviders)[] {
  return [provideHttpClient(withInterceptors([errorInterceptor])), provideHttpClientTesting(), provideRouter([])];
}

/** Simula una sesión iniciada con el rol indicado. */
export function loginComo(rol: Rol, id = 1): void {
  const user: AuthenticatedUser = { id, nombreCompleto: 'Usuario Prueba', email: 'u@horizonte.edu.pe', rol, token: 't' };
  localStorage.setItem('edututor.session', JSON.stringify(user));
}

export function httpMock(): HttpTestingController {
  return TestBed.inject(HttpTestingController);
}

/** Espera la petición cuya URL (sin query) coincide y devuelve la petición. */
export function expectUrl(http: HttpTestingController, method: string, url: string) {
  return http.expectOne((r) => r.method === method && r.url === url);
}
