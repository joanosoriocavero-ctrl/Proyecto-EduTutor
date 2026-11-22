export type Rol = 'ALUMNO' | 'TUTOR' | 'COORDINADOR';

export interface SignInRequest {
  email: string;
  password: string;
}

export interface AuthenticatedUser {
  id: number;
  nombreCompleto: string;
  email: string;
  rol: Rol;
  token: string;
}

export interface ApiError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
}
