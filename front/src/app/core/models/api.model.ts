import { Rol } from './auth.model';

// ---------- M1: IAM y académico ----------
export interface AlumnoPerfil {
  id: number;
  codigo: string;
  carrera: string;
  ciclo: number;
}

export interface TutorPerfil {
  id: number;
  especialidad: string;
  maxHorasSemana: number;
  cursoIds: number[];
}

export interface Usuario {
  id: number;
  nombres: string;
  apellidos: string;
  nombreCompleto: string;
  email: string;
  rol: Rol;
  activo: boolean;
  createdAt: string;
  alumno: AlumnoPerfil | null;
  tutor: TutorPerfil | null;
}

export interface DatosAlumno {
  codigo: string;
  carrera: string;
  ciclo: number;
}

export interface DatosTutor {
  especialidad: string;
  maxHorasSemana?: number | null;
}

export interface SaveUsuario {
  nombres: string;
  apellidos: string;
  email: string;
  password?: string;
  rol?: Rol;
  alumno?: DatosAlumno | null;
  tutor?: DatosTutor | null;
}

export interface Curso {
  id: number;
  codigo: string;
  nombre: string;
  descripcion: string | null;
  activo: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CursoResumen {
  id: number;
  codigo: string;
  nombre: string;
}

export interface SaveCurso {
  codigo: string;
  nombre: string;
  descripcion?: string | null;
}

export interface Tutor {
  id: number;
  usuarioId: number;
  nombreCompleto: string;
  email: string;
  especialidad: string;
  maxHorasSemana: number;
  activo: boolean;
  cursos: CursoResumen[];
}

// ---------- M2: disponibilidad y reservas ----------
export type Modalidad = 'PRESENCIAL' | 'VIRTUAL';
export type EstadoDisponibilidad = 'LIBRE' | 'RESERVADO' | 'BLOQUEADO';
export type EstadoSesion = 'RESERVADA' | 'CANCELADA' | 'CANCELADA_TARDIA' | 'REALIZADA' | 'NO_ASISTIO';

export interface TutorResumen {
  id: number;
  nombreCompleto: string;
  especialidad: string;
}

export interface Disponibilidad {
  id: number;
  tutorId: number;
  fecha: string;
  horaInicio: string;
  horaFin: string;
  modalidad: Modalidad;
  estado: EstadoDisponibilidad;
  duracionMinutos: number;
}

export interface RegistrarDisponibilidad {
  fecha: string;
  horaInicio: string;
  horaFin: string;
  modalidad: Modalidad;
}

export interface DisponibilidadLibre {
  id: number;
  fecha: string;
  horaInicio: string;
  horaFin: string;
  modalidad: Modalidad;
  tutor: TutorResumen;
}

export interface Reserva {
  id: number;
  estado: EstadoSesion;
  tema: string;
  fecha: string;
  horaInicio: string;
  horaFin: string;
  modalidad: Modalidad;
  curso: CursoResumen;
  tutor: TutorResumen;
  createdAt: string;
}

export interface ReservarSesion {
  disponibilidadId: number;
  cursoId: number;
  tema: string;
}

// ---------- M3: ejecución de sesiones ----------
export type EstadoAsistencia = 'ASISTIO' | 'TARDANZA' | 'NO_ASISTIO';

export interface AlumnoResumen {
  id: number;
  codigo: string;
  nombreCompleto: string;
  email?: string;
  carrera: string;
  ciclo: number;
}

export interface Asistencia {
  id: number;
  sesionId: number;
  estado: EstadoAsistencia;
  registradoEn: string;
}

export interface SesionAgenda {
  id: number;
  fecha: string;
  horaInicio: string;
  horaFin: string;
  modalidad: Modalidad;
  estado: EstadoSesion;
  tema: string;
  alumno: AlumnoResumen;
  curso: CursoResumen;
  asistencia: Asistencia | null;
  puedeRegistrarAsistencia: boolean;
}

export interface Observacion {
  id: number;
  sesionId: number;
  contenido: string;
  recomendacion: string | null;
  createdAt: string;
}

export interface RegistrarObservacion {
  contenido: string;
  recomendacion?: string | null;
}

export interface HistorialItem {
  id: number;
  fecha: string;
  horaInicio: string;
  horaFin: string;
  modalidad: Modalidad;
  estado: EstadoSesion;
  tema: string;
  tutor: TutorResumen;
  curso: CursoResumen;
  asistencia: EstadoAsistencia | null;
  observaciones: Observacion[];
}

export interface Historial {
  alumno: AlumnoResumen;
  totalSesiones: number;
  sesiones: HistorialItem[];
}

// ---------- M4: seguimiento y reportes ----------
export type EstadoAlerta = 'ABIERTA' | 'EN_SEGUIMIENTO' | 'CERRADA';
export type OrigenAlerta = 'MANUAL' | 'AUTOMATICA';

export interface AlertaRiesgo {
  id: number;
  alumno: AlumnoResumen;
  origen: OrigenAlerta;
  motivo: string;
  descripcion: string | null;
  estado: EstadoAlerta;
  createdAt: string;
  updatedAt: string;
}

export interface CrearAlerta {
  alumnoId: number;
  motivo: string;
  descripcion?: string | null;
}

export interface AlumnoEnRiesgo {
  alumno: AlumnoResumen;
  totalAlertasActivas: number;
  alertas: AlertaRiesgo[];
}

export interface Pagina<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface Evaluacion {
  id: number;
  sesionId: number;
  puntuacion: number;
  comentario: string | null;
  createdAt: string;
}

export interface RegistrarEvaluacion {
  puntuacion: number;
  comentario?: string | null;
}

export interface Dashboard {
  desde: string;
  hasta: string;
  sesiones: {
    programadas: number;
    realizadas: number;
    noAsistio: number;
    pendientes: number;
    canceladas: number;
    canceladasTardias: number;
  };
  tasaAsistencia: number;
  totalEvaluaciones: number;
  satisfaccionPromedio: number;
  alertasActivas: number;
  alumnosEnRiesgo: number;
  horasTotales: number;
  horasPorTutor: { tutorId: number; nombreCompleto: string; sesionesRealizadas: number; horas: number }[];
}
