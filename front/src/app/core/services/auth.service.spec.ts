import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { provideRouter } from '@angular/router';
import { environment } from '../../../environments/environment';
import { AuthenticatedUser } from '../models/auth.model';
import { AuthService } from './auth.service';

@Component({ template: '' })
class DummyPage {}

describe('AuthService (HU01)', () => {
  let service: AuthService;
  let http: HttpTestingController;

  const user: AuthenticatedUser = {
    id: 1,
    nombreCompleto: 'Ana Pérez',
    email: 'ana@horizonte.edu.pe',
    rol: 'ALUMNO',
    token: 'jwt-token',
  };

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([{ path: 'login', component: DummyPage }])],
    });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('guarda el token y el rol al iniciar sesión', () => {
    service.signIn({ email: user.email, password: 'secreto' }).subscribe();

    const req = http.expectOne(`${environment.apiUrl}/auth/sign-in`);
    expect(req.request.method).toBe('POST');
    req.flush(user);

    expect(service.isAuthenticated()).toBe(true);
    expect(service.token()).toBe('jwt-token');
    expect(service.hasRole('ALUMNO')).toBe(true);
    expect(service.hasRole('COORDINADOR')).toBe(false);
  });

  it('limpia la sesión al cerrar sesión', () => {
    service.signIn({ email: user.email, password: 'secreto' }).subscribe();
    http.expectOne(`${environment.apiUrl}/auth/sign-in`).flush(user);

    service.signOut();

    expect(service.isAuthenticated()).toBe(false);
    expect(localStorage.getItem('edututor.session')).toBeNull();
  });
});
