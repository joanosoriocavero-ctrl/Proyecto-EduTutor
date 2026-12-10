import { Type } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpTestingController } from '@angular/common/http/testing';
import { MAT_DIALOG_DATA, MatDialog, MatDialogRef } from '@angular/material/dialog';
import { MatTabGroup } from '@angular/material/tabs';
import { By } from '@angular/platform-browser';
import { Router } from '@angular/router';
import { of } from 'rxjs';
import { Cursos } from '../academic/pages/cursos/cursos';
import {
  AlertaRiesgo, Curso, Disponibilidad, DisponibilidadLibre, Historial, Reserva, SesionAgenda, Usuario,
} from '../core/models/api.model';
import { Usuarios } from '../iam/pages/usuarios/usuarios';
import { BuscarTutor } from '../scheduling/pages/buscar-tutor/buscar-tutor';
import { DisponibilidadPage } from '../scheduling/pages/disponibilidad/disponibilidad';
import { MisReservas } from '../scheduling/pages/mis-reservas/mis-reservas';
import { Agenda } from '../sessions/pages/agenda/agenda';
import { ObservacionesDialog } from '../sessions/pages/agenda/observaciones-dialog';
import { HistorialPage } from '../sessions/pages/historial/historial';
import { hoy, inicioSemana, sumarDias } from '../shared/utils/fechas';
import { Alertas } from '../tracking/pages/alertas/alertas';
import { API, expectUrl, loginComo, testProviders } from './test-helpers';

/**
 * Flujos completos de las pantallas: casos felices, confirmaciones rechazadas, errores del API y
 * navegación entre periodos. Complementa a pages.spec.ts.
 */

/** MatDialog falso cuyo resultado se puede cambiar en cada prueba. */
function dialogFalso() {
  let resultado: unknown;
  const open = vi.fn(() => ({ afterClosed: () => of(resultado) }));
  return { open, devolver: (r: unknown) => (resultado = r) };
}

function crear<T>(componente: Type<T>, antes?: (f: ComponentFixture<T>) => void) {
  const dialog = dialogFalso();
  TestBed.configureTestingModule({
    imports: [componente],
    providers: [...testProviders(), { provide: MatDialog, useValue: dialog }],
  });
  const fixture = TestBed.createComponent(componente);
  antes?.(fixture);
  fixture.detectChanges();
  const http = TestBed.inject(HttpTestingController);
  const cmp = fixture.componentInstance as Record<string, any>;
  const text = () => (fixture.nativeElement as HTMLElement).textContent ?? '';
  const render = () => {
    fixture.detectChanges();
    return text();
  };
  return { fixture, http, dialog, cmp, text, render };
}

const alumno = { id: 7, codigo: 'A001', nombreCompleto: 'Ana Alumna', carrera: 'Sistemas', ciclo: 3 };
const curso: Curso = { id: 1, codigo: 'MAT-101', nombre: 'Matemática', descripcion: null, activo: true, createdAt: '', updatedAt: '' };
const tutorLuis = { id: 4, nombreCompleto: 'Luis Tutor', especialidad: 'Cálculo' };
const tutorEva = { id: 5, nombreCompleto: 'Eva Tutora', especialidad: 'Álgebra' };
const error = (status: number) => ({ status, statusText: 'Error' });

describe('Historial (HU12)', () => {
  beforeEach(() => localStorage.clear());

  const historial: Historial = {
    alumno,
    totalSesiones: 2,
    sesiones: [
      {
        id: 1, fecha: '2026-12-07', horaInicio: '10:00', horaFin: '11:00', modalidad: 'VIRTUAL', estado: 'REALIZADA',
        tema: 'Límites', tutor: tutorLuis, curso: { id: 1, codigo: 'MAT', nombre: 'Matemática' }, asistencia: 'TARDANZA',
        observaciones: [
          { id: 1, sesionId: 1, contenido: 'Repasar límites laterales', recomendacion: 'Practicar ejercicios', createdAt: '2026-12-07T11:05:00' },
          { id: 2, sesionId: 1, contenido: 'Buena participación', recomendacion: null, createdAt: '2026-12-07T11:06:00' },
        ],
      },
      {
        id: 2, fecha: '2026-12-08', horaInicio: '15:00', horaFin: '16:00', modalidad: 'PRESENCIAL', estado: 'CANCELADA',
        tema: 'Derivadas', tutor: tutorEva, curso: { id: 1, codigo: 'MAT', nombre: 'Matemática' }, asistencia: null, observaciones: [],
      },
    ],
  };

  it('muestra el historial de un alumno con sesiones, asistencia y observaciones', () => {
    const { http, render } = crear(HistorialPage, (f) => f.componentRef.setInput('alumnoId', '7'));
    expectUrl(http, 'GET', `${API}/alumnos/7/historial`).flush(historial);
    const t = render();

    expect(t).toContain('Historial del alumno');
    expect(t).toContain('A001 · Sistemas · ciclo 3 · 2 sesiones');
    expect(t).toContain('Luis Tutor');
    expect(t).toContain('Eva Tutora');
    expect(t).toContain('Repasar límites laterales');
    expect(t).toContain('Recomendación: Practicar ejercicios');
    expect(t).toContain('Buena participación');
    expect(t).toContain('Tema: Límites');
    expect(t).not.toContain('Aún no hay sesiones');
  });

  it('al cambiar de alumno limpia el anterior y vuelve a consultar', () => {
    const { fixture, http, render } = crear(HistorialPage);
    expectUrl(http, 'GET', `${API}/alumnos/me/historial`).flush(historial);
    expect(render()).toContain('Mi historial');

    fixture.componentRef.setInput('alumnoId', '9');
    const t = render();
    expect(t).not.toContain('Repasar límites laterales');
    expectUrl(http, 'GET', `${API}/alumnos/9/historial`).flush({}, error(404));
    expect(render()).toContain('el alumno no existe');
  });
});

describe('Buscar tutor (HU06, HU07)', () => {
  beforeEach(() => localStorage.clear());

  const bloque = (id: number, tutor = tutorLuis): DisponibilidadLibre => ({
    id, fecha: sumarDias(hoy(), 2), horaInicio: `${10 + id}:00`, horaFin: `${11 + id}:00`, modalidad: 'VIRTUAL', tutor,
  });

  function iniciar() {
    const ctx = crear(BuscarTutor);
    expectUrl(ctx.http, 'GET', `${API}/cursos`).flush([curso]);
    return ctx;
  }

  it('solo lista cursos activos y no busca sin curso seleccionado', () => {
    const { http, cmp } = crear(BuscarTutor);
    const req = expectUrl(http, 'GET', `${API}/cursos`);
    expect(req.request.params.get('activo')).toBe('true');
    req.flush([curso]);

    cmp['buscar']();
    http.expectNone(`${API}/disponibilidades`);
    expect(cmp['form'].touched).toBe(true);
  });

  it('agrupa los horarios libres por tutor y envía los filtros', () => {
    const { http, cmp, render } = iniciar();
    cmp['form'].patchValue({ cursoId: 1, fecha: sumarDias(hoy(), 2), modalidad: 'VIRTUAL' });
    cmp['buscar']();
    expect(cmp['loading']()).toBe(true);
    const req = expectUrl(http, 'GET', `${API}/disponibilidades`);
    expect(req.request.params.get('cursoId')).toBe('1');
    expect(req.request.params.get('modalidad')).toBe('VIRTUAL');
    req.flush([bloque(1), bloque(2), bloque(3, tutorEva)]);

    const t = render();
    expect(cmp['loading']()).toBe(false);
    expect(t).toContain('Luis Tutor');
    expect(t).toContain('Cálculo · 2 horarios libres');
    expect(t).toContain('Álgebra · 1 horarios libres');
    expect(t).toContain('11:00 – 12:00');
    expect(t).toContain('Virtual');
  });

  it('si la búsqueda falla deja de cargar sin mostrar resultados', () => {
    const { http, cmp, render } = iniciar();
    cmp['form'].patchValue({ cursoId: 1 });
    cmp['buscar']();
    expectUrl(http, 'GET', `${API}/disponibilidades`).flush({ message: 'x' }, error(500));
    expect(cmp['loading']()).toBe(false);
    expect(render()).not.toContain('No hay horarios disponibles');
  });

  it('al reservar va a Mis reservas', () => {
    const { http, cmp, dialog } = iniciar();
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    cmp['form'].patchValue({ cursoId: 1 });
    dialog.devolver({ id: 30 });

    cmp['reservar'](bloque(1));

    expect(dialog.open).toHaveBeenCalledWith(expect.anything(), { data: { bloque: bloque(1), curso } });
    expect(navigate).toHaveBeenCalledWith(['/reservas']);
    http.expectNone(`${API}/disponibilidades`);
  });

  it('si cierra el diálogo sin reservar refresca los horarios', () => {
    const { http, cmp, dialog } = iniciar();
    cmp['form'].patchValue({ cursoId: 1 });
    dialog.devolver(undefined);

    cmp['reservar'](bloque(1));

    expectUrl(http, 'GET', `${API}/disponibilidades`).flush([]);
  });
});

describe('Mi agenda (HU09, HU10, HU11)', () => {
  beforeEach(() => localStorage.clear());

  const sesion = (id: number, cambios: Partial<SesionAgenda> = {}): SesionAgenda => ({
    id, fecha: hoy(), horaInicio: '09:00', horaFin: '10:00', modalidad: 'VIRTUAL', estado: 'RESERVADA', tema: 'Integrales',
    alumno, curso: { id: 1, codigo: 'MAT', nombre: 'Matemática' }, asistencia: null, puedeRegistrarAsistencia: false, ...cambios,
  });

  it('cambia a vista semanal, navega entre semanas y vuelve a hoy', () => {
    const { http, cmp, render } = crear(Agenda);
    expectUrl(http, 'GET', `${API}/agenda`).flush([]);
    expect(render()).toContain('No tienes sesiones este día');

    cmp['cambiarVista']('semana');
    const lunes = inicioSemana(hoy());
    const req = expectUrl(http, 'GET', `${API}/agenda`);
    expect(req.request.params.get('desde')).toBe(lunes);
    expect(req.request.params.get('hasta')).toBe(sumarDias(lunes, 6));
    req.flush([sesion(1, { estado: 'REALIZADA', asistencia: { id: 1, sesionId: 1, estado: 'ASISTIO', registradoEn: '' } })]);
    const t = render();
    expect(t).toContain('Semana del');
    expect(t).toContain('Observaciones');

    cmp['mover'](1);
    expect(expectUrl(http, 'GET', `${API}/agenda`).request.params.get('desde')).toBe(sumarDias(lunes, 7));
    cmp['irAHoy']();
    const deHoy = expectUrl(http, 'GET', `${API}/agenda`);
    expect(deHoy.request.params.get('desde')).toBe(lunes);
    deHoy.flush([]);
    expect(render()).toContain('No tienes sesiones esta semana');

    cmp['cambiarVista']('dia');
    expect(expectUrl(http, 'GET', `${API}/agenda`).request.params.get('desde')).toBe(hoy());
    cmp['mover'](-1);
    expect(expectUrl(http, 'GET', `${API}/agenda`).request.params.get('desde')).toBe(sumarDias(hoy(), -1));
    cmp['irAHoy']();
    expect(expectUrl(http, 'GET', `${API}/agenda`).request.params.get('desde')).toBe(hoy());
  });

  it('no registra asistencia si el tutor no confirma', () => {
    const { http, cmp, dialog } = crear(Agenda);
    expectUrl(http, 'GET', `${API}/agenda`).flush([sesion(3, { puedeRegistrarAsistencia: true })]);
    dialog.devolver(false);

    cmp['registrarAsistencia'](sesion(3), 'NO_ASISTIO');

    http.expectNone(`${API}/sesiones/3/asistencia`);
  });

  it('registra la asistencia confirmada y recarga la agenda', () => {
    const { http, cmp, dialog } = crear(Agenda);
    expectUrl(http, 'GET', `${API}/agenda`).flush([]);
    dialog.devolver(true);

    cmp['registrarAsistencia'](sesion(3), 'TARDANZA');

    expectUrl(http, 'POST', `${API}/sesiones/3/asistencia`).flush({ id: 1, sesionId: 3, estado: 'TARDANZA', registradoEn: '' });
    expectUrl(http, 'GET', `${API}/agenda`).flush([]);
  });

  it('abre las observaciones de la sesión', () => {
    const { http, cmp, dialog } = crear(Agenda);
    expectUrl(http, 'GET', `${API}/agenda`).flush([]);
    cmp['observaciones'](sesion(3));
    expect(dialog.open).toHaveBeenCalledWith(ObservacionesDialog, { data: sesion(3), width: '560px' });
  });
});

describe('Observaciones (HU11)', () => {
  function abrir(data: SesionAgenda) {
    TestBed.configureTestingModule({
      imports: [ObservacionesDialog],
      providers: [...testProviders(), { provide: MAT_DIALOG_DATA, useValue: data }, { provide: MatDialogRef, useValue: { close: vi.fn() } }],
    });
    const fixture = TestBed.createComponent(ObservacionesDialog);
    fixture.detectChanges();
    const render = () => {
      fixture.detectChanges();
      return fixture.nativeElement.textContent as string;
    };
    return { cmp: fixture.componentInstance as unknown as Record<string, any>, http: TestBed.inject(HttpTestingController), render };
  }

  const base: SesionAgenda = {
    id: 8, fecha: '2026-12-07', horaInicio: '10:00', horaFin: '11:00', modalidad: 'VIRTUAL', estado: 'REALIZADA', tema: 'Límites',
    alumno, curso: { id: 1, codigo: 'MAT', nombre: 'Matemática' }, asistencia: null, puedeRegistrarAsistencia: false,
  };

  it('en sesiones no realizadas solo muestra las existentes', () => {
    const { http, render } = abrir({ ...base, estado: 'RESERVADA' });
    expectUrl(http, 'GET', `${API}/sesiones/8/observaciones`).flush([]);
    expect(render()).toContain('Solo se registran observaciones en sesiones realizadas');
  });

  it('no envía una descripción en blanco y agrega la registrada a la lista', () => {
    const { cmp, http, render } = abrir(base);
    expectUrl(http, 'GET', `${API}/sesiones/8/observaciones`).flush([
      { id: 1, sesionId: 8, contenido: 'Primera', recomendacion: 'Leer cap. 2', createdAt: '2026-12-07T11:00:00' },
    ]);
    expect(render()).toContain('Recomendación: Leer cap. 2');

    cmp['form'].setValue({ contenido: '   ', recomendacion: '' });
    cmp['guardar']();
    http.expectNone(`${API}/sesiones/8/observaciones`);

    cmp['form'].setValue({ contenido: ' Segunda ', recomendacion: '  ' });
    cmp['guardar']();
    const req = expectUrl(http, 'POST', `${API}/sesiones/8/observaciones`);
    expect(req.request.body).toEqual({ contenido: 'Segunda', recomendacion: null });
    req.flush({ id: 2, sesionId: 8, contenido: 'Segunda', recomendacion: null, createdAt: '2026-12-07T11:10:00' });
    expect(render()).toContain('Segunda');
    expect(cmp['saving']()).toBe(false);
  });

  it('si el registro falla permite reintentar', () => {
    const { cmp, http } = abrir(base);
    expectUrl(http, 'GET', `${API}/sesiones/8/observaciones`).flush([]);
    cmp['form'].setValue({ contenido: 'Texto', recomendacion: 'Rec' });
    cmp['guardar']();
    expectUrl(http, 'POST', `${API}/sesiones/8/observaciones`).flush({ message: 'x' }, error(422));
    expect(cmp['saving']()).toBe(false);
  });
});

describe('Mi disponibilidad (HU05)', () => {
  beforeEach(() => localStorage.clear());

  const lunes = inicioSemana(hoy());
  const bloque = (id: number, estado: Disponibilidad['estado'], dia = 0): Disponibilidad => ({
    id, tutorId: 4, fecha: sumarDias(lunes, dia), horaInicio: '10:00', horaFin: '11:30', modalidad: 'PRESENCIAL', estado, duracionMinutos: 90,
  });

  it('muestra los bloques de la semana y el total de horas', () => {
    const { http, render } = crear(DisponibilidadPage);
    expectUrl(http, 'GET', `${API}/disponibilidades/mias`).flush([bloque(1, 'LIBRE'), bloque(2, 'RESERVADO', 2)]);
    const t = render();
    expect(t).toContain('2 bloques · 3 h publicadas');
    expect(t).toContain('10:00 – 11:30');
    expect(t).toContain('Presencial');
  });

  it('elimina un bloque libre y recarga', () => {
    const { http, cmp } = crear(DisponibilidadPage);
    expectUrl(http, 'GET', `${API}/disponibilidades/mias`).flush([bloque(1, 'LIBRE')]);
    cmp['eliminar'](bloque(1, 'LIBRE'));
    expectUrl(http, 'DELETE', `${API}/disponibilidades/1`).flush(null);
    expectUrl(http, 'GET', `${API}/disponibilidades/mias`).flush([]);
  });

  it('navega entre semanas', () => {
    const { http, cmp } = crear(DisponibilidadPage);
    expectUrl(http, 'GET', `${API}/disponibilidades/mias`).flush([]);
    cmp['moverSemana'](7);
    const req = expectUrl(http, 'GET', `${API}/disponibilidades/mias`);
    expect(req.request.params.get('desde')).toBe(sumarDias(lunes, 7));
    expect(req.request.params.get('hasta')).toBe(sumarDias(lunes, 13));
  });

  it('muestra el error de horario fuera de rango y no envía', () => {
    const { http, cmp, render } = crear(DisponibilidadPage);
    expectUrl(http, 'GET', `${API}/disponibilidades/mias`).flush([]);
    cmp['form'].patchValue({ horaInicio: '06:00', horaFin: '07:00' });
    cmp['registrar']();
    http.expectNone(`${API}/disponibilidades`);
    expect(render()).toContain('entre las 07:00 y las 22:00');
  });

  it('salta a la semana del bloque publicado', () => {
    const { http, cmp } = crear(DisponibilidadPage);
    expectUrl(http, 'GET', `${API}/disponibilidades/mias`).flush([]);
    const fecha = sumarDias(lunes, 10);
    cmp['form'].setValue({ fecha, horaInicio: '08:00', horaFin: '09:00', modalidad: 'VIRTUAL' });
    cmp['registrar']();
    expectUrl(http, 'POST', `${API}/disponibilidades`).flush({ ...bloque(5, 'LIBRE'), fecha });
    expect(expectUrl(http, 'GET', `${API}/disponibilidades/mias`).request.params.get('desde')).toBe(inicioSemana(fecha));
  });

  it('si el API rechaza el bloque vuelve a habilitar el botón', () => {
    const { http, cmp } = crear(DisponibilidadPage);
    expectUrl(http, 'GET', `${API}/disponibilidades/mias`).flush([]);
    cmp['form'].setValue({ fecha: sumarDias(hoy(), 1), horaInicio: '08:00', horaFin: '09:00', modalidad: 'VIRTUAL' });
    cmp['registrar']();
    expect(cmp['saving']()).toBe(true);
    expectUrl(http, 'POST', `${API}/disponibilidades`).flush({ message: 'Se cruza con otro bloque' }, error(409));
    expect(cmp['saving']()).toBe(false);
  });
});

describe('Mis reservas (HU08, HU16)', () => {
  beforeEach(() => localStorage.clear());

  const reserva = (id: number, cambios: Partial<Reserva> = {}): Reserva => ({
    id, estado: 'RESERVADA', tema: 'Series', fecha: sumarDias(hoy(), 5), horaInicio: '10:00', horaFin: '11:00', modalidad: 'VIRTUAL',
    curso: { id: 1, codigo: 'MAT', nombre: 'Matemática' }, tutor: tutorLuis, createdAt: '', ...cambios,
  });

  it('filtra por estado y avisa cuando no hay reservas', () => {
    const { http, cmp, render } = crear(MisReservas);
    expectUrl(http, 'GET', `${API}/reservas/mias`).flush([reserva(1)]);
    expect(render()).toContain('Series');

    cmp['estado'].setValue('CANCELADA');
    const req = expectUrl(http, 'GET', `${API}/reservas/mias`);
    expect(req.request.params.get('estado')).toBe('CANCELADA');
    req.flush([]);
    expect(render()).toContain('No tienes reservas en ese estado');
  });

  it('cancelación tardía: avisa en la confirmación y recarga', () => {
    const { http, cmp, dialog } = crear(MisReservas);
    expectUrl(http, 'GET', `${API}/reservas/mias`).flush([]);
    const pronto = reserva(2, { fecha: hoy(), horaInicio: '23:59', horaFin: '23:59' });
    dialog.devolver(true);

    cmp['cancelar'](pronto);

    const data = (dialog.open.mock.calls[0] as unknown[])[1] as { data: { mensaje: string } };
    expect(data.data.mensaje).toContain('cancelación tardía');
    expectUrl(http, 'PATCH', `${API}/reservas/2/cancelar`).flush({ ...pronto, estado: 'CANCELADA_TARDIA' });
    expectUrl(http, 'GET', `${API}/reservas/mias`).flush([]);
  });

  it('no cancela si el alumno no confirma', () => {
    const { http, cmp, dialog } = crear(MisReservas);
    expectUrl(http, 'GET', `${API}/reservas/mias`).flush([]);
    dialog.devolver(false);
    cmp['cancelar'](reserva(1));
    http.expectNone(`${API}/reservas/1/cancelar`);
  });

  it('reprogramar recarga solo si se completó', () => {
    const { http, cmp, dialog } = crear(MisReservas);
    expectUrl(http, 'GET', `${API}/reservas/mias`).flush([]);

    dialog.devolver(undefined);
    cmp['reprogramar'](reserva(1));
    http.expectNone(`${API}/reservas/mias`);

    dialog.devolver(reserva(1, { fecha: sumarDias(hoy(), 6) }));
    cmp['reprogramar'](reserva(1));
    expectUrl(http, 'GET', `${API}/reservas/mias`).flush([]);
  });

  it('evaluar marca la sesión como evaluada salvo que se cierre sin responder', () => {
    const { http, cmp, dialog } = crear(MisReservas);
    expectUrl(http, 'GET', `${API}/reservas/mias`).flush([]);

    dialog.devolver(undefined);
    cmp['evaluar'](reserva(1));
    expect(cmp['evaluadas']().has(1)).toBe(false);

    dialog.devolver(null);
    cmp['evaluar'](reserva(1));
    expect(cmp['evaluadas']().has(1)).toBe(true);

    dialog.devolver({ id: 9, sesionId: 2, puntuacion: 4, comentario: null, createdAt: '' });
    cmp['evaluar'](reserva(2));
    expect(cmp['evaluadas']().has(2)).toBe(true);
  });
});

describe('Usuarios (HU02)', () => {
  beforeEach(() => localStorage.clear());

  const tutor: Usuario = {
    id: 3, nombres: 'Luis', apellidos: 'Tutor', nombreCompleto: 'Luis Tutor', email: 'l@h.pe', rol: 'TUTOR', activo: false,
    createdAt: '', alumno: null, tutor: { id: 4, especialidad: 'Física', maxHorasSemana: 12, cursoIds: [] },
  } as unknown as Usuario;

  function iniciar(usuarios: Usuario[] = [tutor]) {
    loginComo('COORDINADOR', 1);
    const ctx = crear(Usuarios);
    expectUrl(ctx.http, 'GET', `${API}/usuarios`).flush(usuarios);
    return ctx;
  }

  it('muestra el perfil del tutor y el mensaje sin resultados', () => {
    const { http, cmp, render } = iniciar();
    expect(render()).toContain('Física · 12 h/sem');

    cmp['cargar']();
    expectUrl(http, 'GET', `${API}/usuarios`).flush([]);
    expect(render()).toContain('No hay usuarios con esos filtros');
  });

  it('aplica los filtros con espera para no consultar en cada tecla', () => {
    vi.useFakeTimers();
    try {
      const { http, cmp } = iniciar();
      cmp['filtros'].patchValue({ rol: 'TUTOR', activo: false, q: 'lu' });
      http.expectNone(`${API}/usuarios`);
      vi.advanceTimersByTime(300);
      const req = expectUrl(http, 'GET', `${API}/usuarios`);
      expect(req.request.params.get('rol')).toBe('TUTOR');
      expect(req.request.params.get('activo')).toBe('false');
      expect(req.request.params.get('q')).toBe('lu');
      req.flush([]);
    } finally {
      vi.useRealTimers();
    }
  });

  it('si la carga falla deja de mostrar el indicador', () => {
    const { http, cmp } = iniciar();
    cmp['cargar']();
    expectUrl(http, 'GET', `${API}/usuarios`).flush({ message: 'x' }, error(500));
    expect(cmp['loading']()).toBe(false);
  });

  it('registrar y editar recargan solo si el diálogo devuelve el usuario', () => {
    const { http, cmp, dialog } = iniciar();
    dialog.devolver(undefined);
    cmp['abrir']();
    http.expectNone(`${API}/usuarios`);

    dialog.devolver({ id: 10 });
    cmp['abrir']();
    expect(dialog.open).toHaveBeenLastCalledWith(expect.anything(), { data: null });
    expectUrl(http, 'GET', `${API}/usuarios`).flush([tutor]);

    cmp['abrir'](tutor);
    expect(dialog.open).toHaveBeenLastCalledWith(expect.anything(), { data: tutor });
    expectUrl(http, 'GET', `${API}/usuarios`).flush([tutor]);
  });

  it('restablecer contraseña abre el diálogo con el usuario', () => {
    const { cmp, dialog } = iniciar();
    dialog.devolver(true);
    cmp['restablecer'](tutor);
    expect(dialog.open).toHaveBeenCalledWith(expect.anything(), { data: tutor });
  });

  it('activa un usuario inactivo tras confirmar y no hace nada si se cancela', () => {
    const { http, cmp, dialog } = iniciar();
    dialog.devolver(false);
    cmp['cambiarEstado'](tutor);
    http.expectNone(`${API}/usuarios/3/estado`);

    dialog.devolver(true);
    cmp['cambiarEstado'](tutor);
    const data = (dialog.open.mock.calls[1] as unknown[])[1] as { data: { titulo: string } };
    expect(data.data.titulo).toBe('Activar usuario');
    const req = expectUrl(http, 'PATCH', `${API}/usuarios/3/estado`);
    expect(req.request.body).toEqual({ activo: true });
    req.flush({ ...tutor, activo: true });
    expectUrl(http, 'GET', `${API}/usuarios`).flush([]);
  });
});

describe('Alertas (HU13, HU14)', () => {
  beforeEach(() => localStorage.clear());

  const alerta: AlertaRiesgo = {
    id: 2, alumno, origen: 'MANUAL', motivo: 'BAJO_RENDIMIENTO', descripcion: 'Notas bajas en el parcial', estado: 'ABIERTA',
    createdAt: '', updatedAt: '',
  };

  function iniciar() {
    loginComo('TUTOR');
    const ctx = crear(Alertas);
    expectUrl(ctx.http, 'GET', `${API}/alertas/alumnos-en-riesgo`).flush([]);
    expectUrl(ctx.http, 'GET', `${API}/alertas`).flush({ content: [alerta], page: 0, size: 10, totalElements: 11, totalPages: 2 });
    return ctx;
  }

  it('muestra la descripción de la alerta en la pestaña de todas las alertas', async () => {
    const { fixture, render } = iniciar();
    fixture.debugElement.query(By.directive(MatTabGroup)).componentInstance.selectedIndex = 1;
    fixture.detectChanges();
    await fixture.whenStable();
    const t = render();
    expect(t).toContain('Notas bajas en el parcial');
    expect(t).toContain('Manual');
  });

  it('al filtrar vuelve a la primera página', () => {
    const { http, cmp } = iniciar();
    cmp['paginar']({ pageIndex: 1, pageSize: 5, length: 11 });
    const pagina = expectUrl(http, 'GET', `${API}/alertas`);
    expect(pagina.request.params.get('page')).toBe('1');
    expect(pagina.request.params.get('size')).toBe('5');
    pagina.flush({ content: [], page: 1, size: 5, totalElements: 11, totalPages: 3 });

    cmp['filtros'].patchValue({ estado: 'ABIERTA' });
    const filtrada = expectUrl(http, 'GET', `${API}/alertas`);
    expect(filtrada.request.params.get('page')).toBe('0');
    expect(filtrada.request.params.get('estado')).toBe('ABIERTA');
  });

  it('registrar alerta recarga solo si se creó', () => {
    const { http, cmp, dialog } = iniciar();
    dialog.devolver(undefined);
    cmp['registrar'](alumno);
    http.expectNone(`${API}/alertas`);

    dialog.devolver(alerta);
    cmp['registrar']();
    expect(dialog.open).toHaveBeenLastCalledWith(expect.anything(), { data: null });
    expectUrl(http, 'GET', `${API}/alertas/alumnos-en-riesgo`).flush([]);
    expectUrl(http, 'GET', `${API}/alertas`).flush({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 });
  });

  it('cambiar estado recarga el listado', () => {
    const { http, cmp } = iniciar();
    cmp['cambiarEstado'](alerta, 'EN_SEGUIMIENTO');
    expectUrl(http, 'PATCH', `${API}/alertas/2/estado`).flush({ ...alerta, estado: 'EN_SEGUIMIENTO' });
    expectUrl(http, 'GET', `${API}/alertas/alumnos-en-riesgo`).flush([]);
    expectUrl(http, 'GET', `${API}/alertas`).flush({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 });
  });
});

describe('Cursos (HU04)', () => {
  beforeEach(() => localStorage.clear());

  function iniciar() {
    const ctx = crear(Cursos);
    ctx.http.match((r) => r.url === `${API}/cursos`).forEach((r) => r.flush([curso]));
    ctx.http.match((r) => r.url === `${API}/tutores`).forEach((r) => r.flush([]));
    return ctx;
  }

  it('registrar o editar recarga solo si el diálogo devuelve el curso', () => {
    const { http, cmp, dialog } = iniciar();
    dialog.devolver(undefined);
    cmp['abrir'](curso);
    expect(http.match((r) => r.url === `${API}/cursos`)).toHaveLength(0);

    dialog.devolver(curso);
    cmp['abrir']();
    expect(dialog.open).toHaveBeenLastCalledWith(expect.anything(), { data: null });
    expect(http.match((r) => r.url === `${API}/cursos`).length).toBeGreaterThan(0);
  });

  it('desactiva un curso activo y activa uno inactivo', () => {
    const { http, cmp } = iniciar();
    cmp['cambiarEstado'](curso);
    const req = expectUrl(http, 'PATCH', `${API}/cursos/1/estado`);
    expect(req.request.body).toEqual({ activo: false });
    req.flush({ ...curso, activo: false });
    http.match((r) => r.url === `${API}/cursos`).forEach((r) => r.flush([]));

    cmp['cambiarEstado']({ ...curso, activo: false });
    expect(expectUrl(http, 'PATCH', `${API}/cursos/1/estado`).request.body).toEqual({ activo: true });
  });
});
