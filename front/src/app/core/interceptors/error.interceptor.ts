import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { catchError, throwError } from 'rxjs';
import { ApiError } from '../models/auth.model';
import { AuthService } from '../services/auth.service';

/** Muestra mensajes amigables y cierra la sesión ante un 401 fuera del login. */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const snackBar = inject(MatSnackBar);

  return next(req).pipe(
    catchError((err: HttpErrorResponse) => {
      const isSignIn = req.url.endsWith('/auth/sign-in');
      if (err.status === 401 && !isSignIn) {
        auth.signOut();
      }
      const body = err.error as ApiError | null;
      const message =
        err.status === 0 ? 'No se pudo conectar con el servidor' : (body?.message ?? 'Ocurrió un error inesperado');
      snackBar.open(message, 'Cerrar', { duration: 4000 });
      return throwError(() => err);
    }),
  );
};
