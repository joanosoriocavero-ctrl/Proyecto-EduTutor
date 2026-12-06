/** Textos legibles para los enums de la API. */
export const ETIQUETAS: Record<string, string> = {
  ALUMNO: 'Alumno',
  TUTOR: 'Tutor',
  COORDINADOR: 'Coordinador',
  PRESENCIAL: 'Presencial',
  VIRTUAL: 'Virtual',
  LIBRE: 'Libre',
  RESERVADO: 'Reservado',
  BLOQUEADO: 'Bloqueado',
  RESERVADA: 'Reservada',
  CANCELADA: 'Cancelada',
  CANCELADA_TARDIA: 'Cancelada tarde',
  REALIZADA: 'Realizada',
  NO_ASISTIO: 'No asistió',
  ASISTIO: 'Asistió',
  TARDANZA: 'Tardanza',
  ABIERTA: 'Abierta',
  EN_SEGUIMIENTO: 'En seguimiento',
  CERRADA: 'Cerrada',
  MANUAL: 'Manual',
  AUTOMATICA: 'Automática',
  INASISTENCIA: 'Inasistencia',
  BAJO_RENDIMIENTO: 'Bajo rendimiento',
  PROBLEMAS_PERSONALES: 'Problemas personales',
  DESMOTIVACION: 'Desmotivación',
  OTRO: 'Otro',
};

export function etiqueta(valor: string | null | undefined): string {
  if (!valor) return '';
  return ETIQUETAS[valor] ?? valor.replaceAll('_', ' ').toLowerCase().replace(/^./, (c) => c.toUpperCase());
}
