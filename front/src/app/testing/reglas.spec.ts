import { FormControl, FormGroup } from '@angular/forms';
import { AlumnoResumen, DisponibilidadLibre, Reserva, SesionAgenda } from '../core/models/api.model';
import { agruparPorTutor } from '../scheduling/pages/buscar-tutor/buscar-tutor';
import { bloqueValidator } from '../scheduling/pages/disponibilidad/disponibilidad';
import { horasParaInicio, puedeEvaluar, puedeModificar } from '../scheduling/pages/mis-reservas/mis-reservas';
import { resumenAgenda } from '../sessions/pages/agenda/agenda';
import { etiqueta } from '../shared/utils/etiquetas';
import { fechaHora, formatFecha, inicioSemana, minutosEntre, parseFecha, sumarDias, toIsoDate } from '../shared/utils/fechas';
import { toParams } from '../shared/utils/http-params';
import { alumnosUnicos } from '../tracking/pages/alertas/alerta-dialog';
import { siguientesEstados } from '../tracking/pages/alertas/alertas';

describe('Utilidades de fechas', () => {
  it('no desfasa el día por la zona horaria', () => {
    expect(parseFecha('2026-12-07').getDate()).toBe(7);
    expect(toIsoDate(new Date(2026, 0, 5))).toBe('2026-01-05');
  });

  it('suma días y calcula el lunes de la semana', () => {
    expect(sumarDias('2026-12-30', 3)).toBe('2027-01-02');
    expect(inicioSemana('2026-12-10')).toBe('2026-12-07'); // jueves -> lunes
    expect(inicioSemana('2026-12-13')).toBe('2026-12-07'); // domingo -> lunes anterior
  });

  it('formatea fechas y minutos', () => {
    expect(formatFecha('2026-12-07')).toBe('lun 07/12/2026');
    expect(formatFecha(null)).toBe('');
    expect(minutosEntre('09:30', '11:00')).toBe(90);
    expect(fechaHora('2026-12-07', '10:15').getHours()).toBe(10);
  });
});

describe('Etiquetas y parámetros', () => {
  it('traduce enums y da formato a valores desconocidos', () => {
    expect(etiqueta('CANCELADA_TARDIA')).toBe('Cancelada tarde');
    expect(etiqueta('FALTA_DE_TIEMPO')).toBe('Falta de tiempo');
    expect(etiqueta(null)).toBe('');
  });

  it('omite parámetros vacíos', () => {
    const p = toParams({ a: 1, b: null, c: undefined, d: '', e: false });
    expect(p.keys()).toEqual(['a', 'e']);
  });
});

describe('HU05 - validación de bloque', () => {
  const grupo = (inicio: string, fin: string) =>
    new FormGroup({ horaInicio: new FormControl(inicio), horaFin: new FormControl(fin) });

  it('acepta bloques de 30 a 120 minutos entre 07:00 y 22:00', () => {
    expect(bloqueValidator(grupo('09:00', '09:30'))).toBeNull();
    expect(bloqueValidator(grupo('20:00', '22:00'))).toBeNull();
  });

  it('rechaza duración fuera de rango y horario fuera de 07:00-22:00', () => {
    expect(bloqueValidator(grupo('09:00', '09:15'))).toEqual({ duracion: true });
    expect(bloqueValidator(grupo('09:00', '11:30'))).toEqual({ duracion: true });
    expect(bloqueValidator(grupo('06:30', '07:30'))).toEqual({ fueraDeHorario: true });
    expect(bloqueValidator(grupo('21:30', '22:30'))).toEqual({ fueraDeHorario: true });
    expect(bloqueValidator(grupo('', '10:00'))).toBeNull();
  });
});

describe('HU06 - agrupar horarios por tutor', () => {
  it('junta los bloques de cada tutor', () => {
    const b = (id: number, tutorId: number) =>
      ({ id, tutor: { id: tutorId, nombreCompleto: 'T' + tutorId, especialidad: 'x' } }) as DisponibilidadLibre;
    const grupos = agruparPorTutor([b(1, 10), b(2, 20), b(3, 10)]);
    expect(grupos.map((g) => g.tutor.id)).toEqual([10, 20]);
    expect(grupos[0].bloques.map((x) => x.id)).toEqual([1, 3]);
  });
});

describe('HU08/HU16 - acciones sobre una reserva', () => {
  const ahora = new Date(2026, 11, 7, 8, 0);
  const reserva = (estado: Reserva['estado'], fecha: string, inicio = '10:00', fin = '11:00') =>
    ({ id: 1, estado, fecha, horaInicio: inicio, horaFin: fin }) as Reserva;

  it('permite cancelar o reprogramar solo reservas futuras', () => {
    expect(puedeModificar(reserva('RESERVADA', '2026-12-07'), ahora)).toBe(true);
    expect(puedeModificar(reserva('RESERVADA', '2026-12-06'), ahora)).toBe(false);
    expect(puedeModificar(reserva('CANCELADA', '2026-12-09'), ahora)).toBe(false);
    expect(horasParaInicio(reserva('RESERVADA', '2026-12-07'), ahora)).toBe(2);
  });

  it('permite evaluar sesiones realizadas hasta 7 días después del fin', () => {
    expect(puedeEvaluar(reserva('REALIZADA', '2026-12-06'), ahora)).toBe(true);
    expect(puedeEvaluar(reserva('REALIZADA', '2026-11-29'), ahora)).toBe(false);
    expect(puedeEvaluar(reserva('REALIZADA', '2026-12-07'), ahora)).toBe(false); // aún no termina
    expect(puedeEvaluar(reserva('NO_ASISTIO', '2026-12-06'), ahora)).toBe(false);
  });
});

describe('HU09 - resumen de la agenda', () => {
  it('cuenta sesiones y horas sin las canceladas', () => {
    const s = (estado: SesionAgenda['estado'], inicio: string, fin: string) =>
      ({ estado, horaInicio: inicio, horaFin: fin }) as SesionAgenda;
    const r = resumenAgenda([s('RESERVADA', '09:00', '10:00'), s('REALIZADA', '10:00', '10:30'), s('CANCELADA', '11:00', '12:00')]);
    expect(r).toEqual({ sesiones: 2, horas: 1.5, pendientes: 1 });
  });
});

describe('HU13/HU14 - alertas', () => {
  it('solo permite avanzar de estado', () => {
    expect(siguientesEstados('ABIERTA')).toEqual(['EN_SEGUIMIENTO', 'CERRADA']);
    expect(siguientesEstados('EN_SEGUIMIENTO')).toEqual(['CERRADA']);
    expect(siguientesEstados('CERRADA')).toEqual([]);
  });

  it('quita alumnos repetidos y los ordena por nombre', () => {
    const a = (id: number, nombre: string) => ({ id, nombreCompleto: nombre }) as AlumnoResumen;
    expect(alumnosUnicos([a(2, 'Zoe'), a(1, 'Ana'), a(2, 'Zoe')]).map((x) => x.id)).toEqual([1, 2]);
  });
});
