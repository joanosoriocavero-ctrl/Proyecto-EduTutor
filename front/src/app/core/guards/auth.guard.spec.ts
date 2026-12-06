import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { testProviders, loginComo } from '../../testing/test-helpers';
import { authGuard, guestGuard, roleGuard } from './auth.guard';

describe('Guards', () => {
  const ruta = (roles: string[]) => ({ data: { roles } }) as unknown as ActivatedRouteSnapshot;
  const estado = {} as RouterStateSnapshot;
  const run = (fn: () => unknown) => TestBed.runInInjectionContext(fn);

  beforeEach(() => localStorage.clear());

  it('authGuard redirige al login sin sesión', () => {
    TestBed.configureTestingModule({ providers: testProviders() });
    const res = run(() => authGuard(ruta([]), estado)) as UrlTree;
    expect(TestBed.inject(Router).serializeUrl(res)).toBe('/login');
  });

  it('roleGuard deja pasar al rol permitido y redirige a los demás', () => {
    loginComo('TUTOR');
    TestBed.configureTestingModule({ providers: testProviders() });
    expect(run(() => roleGuard(ruta(['TUTOR', 'COORDINADOR']), estado))).toBe(true);
    const res = run(() => roleGuard(ruta(['COORDINADOR']), estado)) as UrlTree;
    expect(TestBed.inject(Router).serializeUrl(res)).toBe('/inicio');
    expect(run(() => authGuard(ruta([]), estado))).toBe(true);
    expect(run(() => guestGuard(ruta([]), estado))).toBeInstanceOf(UrlTree);
  });
});
