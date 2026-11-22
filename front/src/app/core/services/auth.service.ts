import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AuthenticatedUser, Rol, SignInRequest } from '../models/auth.model';

const STORAGE_KEY = 'edututor.session';

/** HU01 - Manejo de sesión (token JWT y usuario autenticado). */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly _user = signal<AuthenticatedUser | null>(this.restore());

  readonly user = this._user.asReadonly();
  readonly isAuthenticated = computed(() => this._user() !== null);
  readonly rol = computed(() => this._user()?.rol ?? null);

  signIn(request: SignInRequest): Observable<AuthenticatedUser> {
    return this.http
      .post<AuthenticatedUser>(`${environment.apiUrl}/auth/sign-in`, request)
      .pipe(tap((user) => this.save(user)));
  }

  signOut(): void {
    localStorage.removeItem(STORAGE_KEY);
    this._user.set(null);
    this.router.navigate(['/login']);
  }

  token(): string | null {
    return this._user()?.token ?? null;
  }

  hasRole(...roles: Rol[]): boolean {
    const rol = this.rol();
    return rol !== null && roles.includes(rol);
  }

  private save(user: AuthenticatedUser): void {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(user));
    this._user.set(user);
  }

  private restore(): AuthenticatedUser | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? (JSON.parse(raw) as AuthenticatedUser) : null;
    } catch {
      return null;
    }
  }
}
