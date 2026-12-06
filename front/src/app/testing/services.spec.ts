import { TestBed } from '@angular/core/testing';
import { HttpTestingController } from '@angular/common/http/testing';
import { CursosService } from '../academic/services/cursos.service';
import { TutoresService } from '../academic/services/tutores.service';
import { UsuariosService } from '../iam/services/usuarios.service';
import { DisponibilidadService } from '../scheduling/services/disponibilidad.service';
import { ReservasService } from '../scheduling/services/reservas.service';
import { SesionesService } from '../sessions/services/sesiones.service';
import { AlertasService } from '../tracking/services/alertas.service';
import { EvaluacionesService } from '../tracking/services/evaluaciones.service';
import { ReportesService } from '../tracking/services/reportes.service';
import { API, expectUrl, testProviders } from './test-helpers';

describe('Servicios HTTP', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: testProviders() });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('UsuariosService (HU02) usa las rutas y métodos correctos', () => {
    const s = TestBed.inject(UsuariosService);
    s.listar({ rol: 'TUTOR', activo: null, q: '' }).subscribe();
    const req = expectUrl(http, 'GET', `${API}/usuarios`);
    expect(req.request.params.get('rol')).toBe('TUTOR');
    expect(req.request.params.has('activo')).toBe(false);
    expect(req.request.params.has('q')).toBe(false);
    req.flush([]);

    s.me().subscribe();
    expectUrl(http, 'GET', `${API}/usuarios/me`).flush({});
    s.crear({ nombres: 'a', apellidos: 'b', email: 'c' }).subscribe();
    expectUrl(http, 'POST', `${API}/usuarios`).flush({});
    s.editar(3, { nombres: 'a', apellidos: 'b', email: 'c' }).subscribe();
    expectUrl(http, 'PUT', `${API}/usuarios/3`).flush({});
    s.cambiarEstado(3, false).subscribe();
    expect(expectUrl(http, 'PATCH', `${API}/usuarios/3/estado`).request.body).toEqual({ activo: false });
    s.restablecerPassword(3, 'Clave2026').subscribe();
    expect(expectUrl(http, 'PATCH', `${API}/usuarios/3/password`).request.body).toEqual({ password: 'Clave2026' });
  });

  it('CursosService (HU04) y TutoresService (HU03)', () => {
    const cursos = TestBed.inject(CursosService);
    cursos.listar({ activo: true }).subscribe();
    expect(expectUrl(http, 'GET', `${API}/cursos`).request.params.get('activo')).toBe('true');
    cursos.crear({ codigo: 'MAT', nombre: 'Mat' }).subscribe();
    expectUrl(http, 'POST', `${API}/cursos`).flush({});
    cursos.editar(2, { codigo: 'MAT', nombre: 'Mat' }).subscribe();
    expectUrl(http, 'PUT', `${API}/cursos/2`).flush({});
    cursos.cambiarEstado(2, true).subscribe();
    expectUrl(http, 'PATCH', `${API}/cursos/2/estado`).flush({});
    cursos.tutores(2).subscribe();
    expectUrl(http, 'GET', `${API}/cursos/2/tutores`).flush([]);

    const tutores = TestBed.inject(TutoresService);
    tutores.listar({ soloActivos: false }).subscribe();
    expect(expectUrl(http, 'GET', `${API}/tutores`).request.params.get('soloActivos')).toBe('false');
    tutores.asignarCurso(4, 2).subscribe();
    expectUrl(http, 'POST', `${API}/tutores/4/cursos/2`).flush({});
    tutores.retirarCurso(4, 2).subscribe();
    expectUrl(http, 'DELETE', `${API}/tutores/4/cursos/2`).flush({});
  });

  it('DisponibilidadService (HU05, HU06) y ReservasService (HU07, HU08)', () => {
    const d = TestBed.inject(DisponibilidadService);
    d.registrar({ fecha: '2026-12-10', horaInicio: '10:00', horaFin: '11:00', modalidad: 'VIRTUAL' }).subscribe();
    expectUrl(http, 'POST', `${API}/disponibilidades`).flush({});
    d.mias('2026-12-07', '2026-12-13').subscribe();
    const mias = expectUrl(http, 'GET', `${API}/disponibilidades/mias`);
    expect(mias.request.params.get('desde')).toBe('2026-12-07');
    mias.flush([]);
    d.eliminar(9).subscribe();
    expectUrl(http, 'DELETE', `${API}/disponibilidades/9`).flush(null);
    d.buscar({ cursoId: 1, modalidad: 'PRESENCIAL' }).subscribe();
    const buscar = expectUrl(http, 'GET', `${API}/disponibilidades`);
    expect(buscar.request.params.get('cursoId')).toBe('1');
    expect(buscar.request.params.get('modalidad')).toBe('PRESENCIAL');
    buscar.flush([]);

    const r = TestBed.inject(ReservasService);
    r.reservar({ disponibilidadId: 1, cursoId: 2, tema: 'Derivadas' }).subscribe();
    expectUrl(http, 'POST', `${API}/reservas`).flush({});
    r.mias('RESERVADA').subscribe();
    expect(expectUrl(http, 'GET', `${API}/reservas/mias`).request.params.get('estado')).toBe('RESERVADA');
    r.cancelar(5).subscribe();
    expectUrl(http, 'PATCH', `${API}/reservas/5/cancelar`).flush({});
    r.reprogramar(5, 8).subscribe();
    expect(expectUrl(http, 'PATCH', `${API}/reservas/5/reprogramar`).request.body).toEqual({ disponibilidadId: 8 });
  });

  it('SesionesService (HU09-HU12)', () => {
    const s = TestBed.inject(SesionesService);
    s.agenda('2026-12-07', '2026-12-13').subscribe();
    expectUrl(http, 'GET', `${API}/agenda`).flush([]);
    s.registrarAsistencia(3, 'TARDANZA').subscribe();
    expect(expectUrl(http, 'POST', `${API}/sesiones/3/asistencia`).request.body).toEqual({ estado: 'TARDANZA' });
    s.observaciones(3).subscribe();
    expectUrl(http, 'GET', `${API}/sesiones/3/observaciones`).flush([]);
    s.registrarObservacion(3, { contenido: 'Bien' }).subscribe();
    expectUrl(http, 'POST', `${API}/sesiones/3/observaciones`).flush({});
    s.miHistorial().subscribe();
    expectUrl(http, 'GET', `${API}/alumnos/me/historial`).flush({});
    s.historial(7).subscribe();
    expectUrl(http, 'GET', `${API}/alumnos/7/historial`).flush({});
  });

  it('AlertasService, EvaluacionesService y ReportesService (HU13-HU16)', () => {
    const a = TestBed.inject(AlertasService);
    a.crear({ alumnoId: 1, motivo: 'OTRO' }).subscribe();
    expectUrl(http, 'POST', `${API}/alertas`).flush({});
    a.listar({ estado: 'ABIERTA', page: 1, size: 10 }).subscribe();
    const listar = expectUrl(http, 'GET', `${API}/alertas`);
    expect(listar.request.params.get('page')).toBe('1');
    listar.flush({ content: [], page: 1, size: 10, totalElements: 0, totalPages: 0 });
    a.alumnosEnRiesgo().subscribe();
    expectUrl(http, 'GET', `${API}/alertas/alumnos-en-riesgo`).flush([]);
    a.cambiarEstado(2, 'CERRADA').subscribe();
    expectUrl(http, 'PATCH', `${API}/alertas/2/estado`).flush({});

    const e = TestBed.inject(EvaluacionesService);
    e.evaluar(4, { puntuacion: 5 }).subscribe();
    expectUrl(http, 'POST', `${API}/sesiones/4/evaluacion`).flush({});
    let resultado: unknown = 'sin respuesta';
    e.obtener(4).subscribe((v) => (resultado = v));
    expectUrl(http, 'GET', `${API}/sesiones/4/evaluacion`).flush({ message: 'x' }, { status: 404, statusText: 'Not Found' });
    expect(resultado).toBeNull();

    TestBed.inject(ReportesService).dashboard('2026-11-01', '2026-11-30').subscribe();
    expect(expectUrl(http, 'GET', `${API}/reportes/dashboard`).request.params.get('hasta')).toBe('2026-11-30');
  });
});
