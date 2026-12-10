import { Type } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpTestingController } from '@angular/common/http/testing';
import { MatDialog } from '@angular/material/dialog';
import { of } from 'rxjs';
import { Cursos } from '../academic/pages/cursos/cursos';
import { TutoresCursos } from '../academic/pages/cursos/tutores-cursos';
import { Curso, Reserva, SesionAgenda, Tutor, Usuario } from '../core/models/api.model';
import { Usuarios } from '../iam/pages/usuarios/usuarios';
import { BuscarTutor } from '../scheduling/pages/buscar-tutor/buscar-tutor';
import { DisponibilidadPage } from '../scheduling/pages/disponibilidad/disponibilidad';
import { MisReservas } from '../scheduling/pages/mis-reservas/mis-reservas';
import { Agenda } from '../sessions/pages/agenda/agenda';
import { HistorialPage } from '../sessions/pages/historial/historial';
import { Home } from '../shared/pages/home/home';
import { hoy, sumarDias } from '../shared/utils/fechas';
import { Alertas } from '../tracking/pages/alertas/alertas';
import { DashboardPage } from '../tracking/pages/dashboard/dashboard';
import { API, expectUrl, loginComo, testProviders } from './test-helpers';

/** MatDialog falso: cada open() devuelve el resultado indicado. */
function dialogQueDevuelve(resultado: unknown) {
  return { open: vi.fn(() => ({ afterClosed: () => of(resultado) })) };
}

function crear<T>(componente: Type<T>, dialogResult: unknown = undefined): {
  fixture: ComponentFixture<T>;
  http: HttpTestingController;
  dialog: ReturnType<typeof dialogQueDevuelve>;
  text: () => string;
} {
  const dialog = dialogQueDevuelve(dialogResult);
  TestBed.configureTestingModule({
    imports: [componente],
    providers: [...testProviders(), { provide: MatDialog, useValue: dialog }],
  });
  const fixture = TestBed.createComponent(componente);
  const http = TestBed.inject(HttpTestingController);
  fixture.detectChanges();
  return { fixture, http, dialog, text: () => (fixture.nativeElement as HTMLElement).textContent ?? '' };
}

const curso: Curso = { id: 1, codigo: 'MAT-101', nombre: 'Matemática', descripcion: null, activo: true, createdAt: '', updatedAt: '' };
const tutor: Tutor = {
  id: 4, usuarioId: 9, nombreCompleto: 'Luis Tutor', email: 'l@h.pe', especialidad: 'Mate', maxHorasSemana: 10, activo: true, cursos: [],
};
const alumno = { id: 7, codigo: 'A001', nombreCompleto: 'Ana Alumna', carrera: 'Sistemas', ciclo: 3 };

describe('Pantallas', () => {
  beforeEach(() => localStorage.clear());

  it('Inicio muestra los accesos del rol', () => {
    loginComo('TUTOR');
    const { text } = crear(Home);
    expect(text()).toContain('Mi agenda');
    expect(text()).not.toContain('Dashboard');
  });

  it('Usuarios (HU02) lista y desactiva previa confirmación', async () => {
    loginComo('COORDINADOR', 1);
    const u: Usuario = {
      id: 2, nombres: 'Ana', apellidos: 'Pérez', nombreCompleto: 'Ana Pérez', email: 'ana@h.pe', rol: 'ALUMNO', activo: true,
      createdAt: '', alumno: { id: 7, codigo: 'A001', carrera: 'Sistemas', ciclo: 3 }, tutor: null,
    };
    const { fixture, http, text } = crear(Usuarios, true);
    expectUrl(http, 'GET', `${API}/usuarios`).flush([u]);
    fixture.detectChanges();
    expect(text()).toContain('Ana Pérez');
    expect(text()).toContain('A001 · Sistemas · ciclo 3');

    (fixture.componentInstance as unknown as { cambiarEstado(u: Usuario): void }).cambiarEstado(u);
    expect(expectUrl(http, 'PATCH', `${API}/usuarios/2/estado`).request.body).toEqual({ activo: false });
  });

  it('Cursos (HU04) carga el catálogo', () => {
    const { fixture, http, text } = crear(Cursos);
    http.match((r) => r.url === `${API}/cursos`).forEach((r) => r.flush([curso]));
    fixture.detectChanges();
    expect(text()).toContain('MAT-101');
  });

  it('Tutores y cursos (HU03) asigna y retira cursos', () => {
    const { fixture, http } = crear(TutoresCursos);
    fixture.componentRef.setInput('cursos', [curso]);
    expectUrl(http, 'GET', `${API}/tutores`).flush([tutor]);
    fixture.detectChanges();
    const cmp = fixture.componentInstance as unknown as {
      asignar(t: Tutor, c: number): void; retirar(t: Tutor, c: number): void; disponiblesPara(t: Tutor): Curso[];
    };
    expect(cmp.disponiblesPara(tutor)).toEqual([curso]);

    cmp.asignar(tutor, 1);
    const conCurso = { ...tutor, cursos: [{ id: 1, codigo: 'MAT-101', nombre: 'Matemática' }] };
    expectUrl(http, 'POST', `${API}/tutores/4/cursos/1`).flush(conCurso);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('MAT-101 · Matemática');
    expect(cmp.disponiblesPara(conCurso)).toEqual([]);

    cmp.retirar(conCurso, 1);
    expectUrl(http, 'DELETE', `${API}/tutores/4/cursos/1`).flush(tutor);
  });

  it('Mi disponibilidad (HU05) publica un bloque válido', () => {
    const { fixture, http } = crear(DisponibilidadPage);
    expectUrl(http, 'GET', `${API}/disponibilidades/mias`).flush([]);
    const cmp = fixture.componentInstance as unknown as { registrar(): void; form: { setValue(v: object): void } };
    const fecha = sumarDias(hoy(), 1);
    cmp.form.setValue({ fecha, horaInicio: '10:00', horaFin: '11:00', modalidad: 'PRESENCIAL' });
    cmp.registrar();
    const req = expectUrl(http, 'POST', `${API}/disponibilidades`);
    expect(req.request.body.modalidad).toBe('PRESENCIAL');
    req.flush({ id: 1, fecha, horaInicio: '10:00', horaFin: '11:00', modalidad: 'PRESENCIAL', estado: 'LIBRE', duracionMinutos: 60, tutorId: 4 });
    expectUrl(http, 'GET', `${API}/disponibilidades/mias`).flush([]);
  });

  it('Mi disponibilidad (HU05) no envía bloques de duración inválida', () => {
    const { fixture, http } = crear(DisponibilidadPage);
    expectUrl(http, 'GET', `${API}/disponibilidades/mias`).flush([]);
    const cmp = fixture.componentInstance as unknown as { registrar(): void; form: { patchValue(v: object): void } };
    cmp.form.patchValue({ horaInicio: '10:00', horaFin: '10:15' });
    cmp.registrar();
    fixture.detectChanges();
    http.expectNone(`${API}/disponibilidades`);
    expect(fixture.nativeElement.textContent).toContain('entre 30 y 120 minutos');
  });

  it('Buscar tutor (HU06) muestra el mensaje sin resultados', () => {
    const { fixture, http, text } = crear(BuscarTutor);
    expectUrl(http, 'GET', `${API}/cursos`).flush([curso]);
    const cmp = fixture.componentInstance as unknown as { buscar(): void; form: { patchValue(v: object): void } };
    cmp.form.patchValue({ cursoId: 1 });
    cmp.buscar();
    expectUrl(http, 'GET', `${API}/disponibilidades`).flush([]);
    fixture.detectChanges();
    expect(text()).toContain('No hay horarios disponibles para este curso');
  });

  it('Mis reservas (HU08, HU16) muestra Evaluar solo si aún no se evaluó', () => {
    const ayer = sumarDias(hoy(), -1);
    const r = (id: number): Reserva => ({
      id, estado: 'REALIZADA', tema: 'Límites', fecha: ayer, horaInicio: '10:00', horaFin: '11:00', modalidad: 'VIRTUAL',
      curso: { id: 1, codigo: 'MAT', nombre: 'Matemática' }, tutor: { id: 4, nombreCompleto: 'Luis', especialidad: 'x' }, createdAt: '',
    });
    const { fixture, http, text } = crear(MisReservas);
    expectUrl(http, 'GET', `${API}/reservas/mias`).flush([r(1), r(2)]);
    expectUrl(http, 'GET', `${API}/sesiones/1/evaluacion`).flush({ id: 1, sesionId: 1, puntuacion: 5, comentario: null, createdAt: '' });
    expectUrl(http, 'GET', `${API}/sesiones/2/evaluacion`).flush({}, { status: 404, statusText: 'Not Found' });
    fixture.detectChanges();
    expect(text()).toContain('evaluada');
    expect(fixture.nativeElement.querySelectorAll('button').length).toBeGreaterThan(0);
    expect(text().match(/Evaluar/g)?.length).toBe(1);
  });

  it('Mis reservas (HU08) cancela previa confirmación', () => {
    const manana = sumarDias(hoy(), 3);
    const reserva: Reserva = {
      id: 5, estado: 'RESERVADA', tema: 'x', fecha: manana, horaInicio: '10:00', horaFin: '11:00', modalidad: 'VIRTUAL',
      curso: { id: 1, codigo: 'MAT', nombre: 'Mat' }, tutor: { id: 4, nombreCompleto: 'Luis', especialidad: 'x' }, createdAt: '',
    };
    const { fixture, http } = crear(MisReservas, true);
    expectUrl(http, 'GET', `${API}/reservas/mias`).flush([reserva]);
    (fixture.componentInstance as unknown as { cancelar(r: Reserva): void }).cancelar(reserva);
    expectUrl(http, 'PATCH', `${API}/reservas/5/cancelar`).flush({ ...reserva, estado: 'CANCELADA' });
    expectUrl(http, 'GET', `${API}/reservas/mias`).flush([]);
  });

  it('Mi agenda (HU09, HU10) muestra el resumen y registra asistencia', () => {
    const sesion: SesionAgenda = {
      id: 3, fecha: hoy(), horaInicio: '09:00', horaFin: '10:30', modalidad: 'PRESENCIAL', estado: 'RESERVADA', tema: 'Integrales',
      alumno, curso: { id: 1, codigo: 'MAT', nombre: 'Matemática' }, asistencia: null, puedeRegistrarAsistencia: true,
    };
    const { fixture, http, text } = crear(Agenda, true);
    expectUrl(http, 'GET', `${API}/agenda`).flush([sesion]);
    fixture.detectChanges();
    expect(text()).toContain('Ana Alumna');
    expect(text()).toContain('1.5');
    (fixture.componentInstance as unknown as { registrarAsistencia(s: SesionAgenda, e: string): void }).registrarAsistencia(sesion, 'ASISTIO');
    expect(expectUrl(http, 'POST', `${API}/sesiones/3/asistencia`).request.body).toEqual({ estado: 'ASISTIO' });
  });

  it('Historial (HU12) carga el del alumno autenticado o el de otro alumno', () => {
    const { fixture, http, text } = crear(HistorialPage);
    expectUrl(http, 'GET', `${API}/alumnos/me/historial`).flush({ alumno, totalSesiones: 0, sesiones: [] });
    fixture.detectChanges();
    expect(text()).toContain('Mi historial');
    expect(text()).toContain('Aún no hay sesiones');

    fixture.componentRef.setInput('alumnoId', '7');
    fixture.detectChanges();
    expectUrl(http, 'GET', `${API}/alumnos/7/historial`).flush({}, { status: 403, statusText: 'Forbidden' });
    fixture.detectChanges();
    expect(text()).toContain('No tienes permiso');
  });

  it('Alumnos en riesgo (HU14) lista y permite al coordinador cambiar el estado', () => {
    loginComo('COORDINADOR');
    const alerta = { id: 2, alumno, origen: 'AUTOMATICA', motivo: 'INASISTENCIA', descripcion: null, estado: 'ABIERTA', createdAt: '', updatedAt: '' };
    const { fixture, http, text } = crear(Alertas);
    expectUrl(http, 'GET', `${API}/alertas/alumnos-en-riesgo`).flush([{ alumno, totalAlertasActivas: 1, alertas: [alerta] }]);
    expectUrl(http, 'GET', `${API}/alertas`).flush({ content: [alerta], page: 0, size: 10, totalElements: 1, totalPages: 1 });
    fixture.detectChanges();
    expect(text()).toContain('Ana Alumna');
    expect(text()).toContain('Inasistencia');
    (fixture.componentInstance as unknown as { cambiarEstado(a: unknown, e: string): void }).cambiarEstado(alerta, 'CERRADA');
    expect(expectUrl(http, 'PATCH', `${API}/alertas/2/estado`).request.body).toEqual({ estado: 'CERRADA' });
  });

  it('Dashboard (HU15) muestra los indicadores y ceros sin datos', () => {
    const { fixture, http, text } = crear(DashboardPage);
    expectUrl(http, 'GET', `${API}/reportes/dashboard`).flush({
      desde: '2026-11-05', hasta: '2026-12-05',
      sesiones: { programadas: 0, realizadas: 0, noAsistio: 0, pendientes: 0, canceladas: 0, canceladasTardias: 0 },
      tasaAsistencia: 0, totalEvaluaciones: 0, satisfaccionPromedio: 0, alertasActivas: 0, alumnosEnRiesgo: 0, horasTotales: 0, horasPorTutor: [],
    });
    fixture.detectChanges();
    expect(text()).toContain('Sesiones realizadas');
    expect(text()).toContain('0%');
    expect(text()).toContain('Sin sesiones realizadas en el rango');
  });

  it('Dashboard (HU15) dibuja la dona de sesiones y los medidores de calidad', () => {
    const { fixture, http, text } = crear(DashboardPage);
    expectUrl(http, 'GET', `${API}/reportes/dashboard`).flush({
      desde: '2026-11-05', hasta: '2026-12-05',
      sesiones: { programadas: 10, realizadas: 6, noAsistio: 2, pendientes: 2, canceladas: 0, canceladasTardias: 0 },
      tasaAsistencia: 75, totalEvaluaciones: 4, satisfaccionPromedio: 2.5, alertasActivas: 1, alumnosEnRiesgo: 1, horasTotales: 6,
      horasPorTutor: [{ tutorId: 4, nombreCompleto: 'Luis Tutor', sesionesRealizadas: 6, horas: 6 }],
    });
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    const segmentos = el.querySelectorAll('circle.segmento');
    expect(segmentos.length).toBe(3);
    expect(segmentos[0].getAttribute('stroke-dasharray')).toBe('60 40');
    expect(segmentos[1].getAttribute('stroke-dashoffset')).toBe('-35');
    expect(text()).toContain('Realizadas 6 · 60%');
    const fills = Array.from(el.querySelectorAll('path.gauge-fill')).map((p) => p.getAttribute('stroke'));
    expect(fills).toEqual(['var(--g-yellow)', 'var(--g-red)', 'var(--g-yellow)']);
    expect(text()).toContain('2.5 / 5');
    expect(text()).toContain('Sesiones completadas');
  });
});
