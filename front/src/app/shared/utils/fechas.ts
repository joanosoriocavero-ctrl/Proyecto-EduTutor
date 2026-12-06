const DIAS = ['dom', 'lun', 'mar', 'mié', 'jue', 'vie', 'sáb'];

/** Convierte "YYYY-MM-DD" en Date local (sin el desfase de zona horaria de new Date(iso)). */
export function parseFecha(iso: string): Date {
  const [y, m, d] = iso.split('-').map(Number);
  return new Date(y, m - 1, d);
}

/** Date -> "YYYY-MM-DD" en hora local. */
export function toIsoDate(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

export function hoy(): string {
  return toIsoDate(new Date());
}

export function sumarDias(iso: string, dias: number): string {
  const date = parseFecha(iso);
  date.setDate(date.getDate() + dias);
  return toIsoDate(date);
}

/** Lunes de la semana de la fecha dada. */
export function inicioSemana(iso: string): string {
  const date = parseFecha(iso);
  const offset = (date.getDay() + 6) % 7;
  date.setDate(date.getDate() - offset);
  return toIsoDate(date);
}

/** "2026-12-07" -> "lun 07/12/2026". */
export function formatFecha(iso: string | null | undefined): string {
  if (!iso) return '';
  const date = parseFecha(iso);
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${DIAS[date.getDay()]} ${pad(date.getDate())}/${pad(date.getMonth() + 1)}/${date.getFullYear()}`;
}

/** Minutos entre dos horas "HH:mm". */
export function minutosEntre(inicio: string, fin: string): number {
  const toMin = (h: string) => {
    const [hh, mm] = h.split(':').map(Number);
    return hh * 60 + mm;
  };
  return toMin(fin) - toMin(inicio);
}

/** Date + "HH:mm" de una sesión -> Date local. */
export function fechaHora(fecha: string, hora: string): Date {
  const date = parseFecha(fecha);
  const [hh, mm] = hora.split(':').map(Number);
  date.setHours(hh, mm, 0, 0);
  return date;
}
