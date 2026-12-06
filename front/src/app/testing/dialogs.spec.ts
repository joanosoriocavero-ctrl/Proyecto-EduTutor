import { Type } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { HttpTestingController } from '@angular/common/http/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { CursoDialog } from '../academic/pages/cursos/curso-dialog';
import { Reserva, SesionAgenda, Usuario } from '../core/models/api.model';
import { PasswordDialog } from '../iam/pages/usuarios/password-dialog';
import { UsuarioDialog } from '../iam/pages/usuarios/usuario-dialog';
import { ReservarDialog } from '../scheduling/pages/buscar-tutor/reservar-dialog';
import { ReprogramarDialog } from '../scheduling/pages/mis-reservas/reprogramar-dialog';
import { ObservacionesDialog } from '../sessions/pages/agenda/observaciones-dialog';
import { ConfirmDialog } from '../shared/components/confirm-dialog';
import { AlertaDialog } from '../tracking/pages/alertas/alerta-dialog';
import { EvaluarDialog } from '../tracking/pages/evaluar-dialog';
import { API, expectUrl, loginComo, testProviders } from './test-helpers';

function abrir<T>(componente: Type<T>, data: unknown) {
  const close = vi.fn();
  TestBed.configureTestingModule({
    imports: [componente],
    providers: [...testProviders(), { provide: MAT_DIALOG_DATA, useValue: data }, { provide: MatDialogRef, useValue: { close } }],
  });
  const fixture = TestBed.createComponent(componente);
  fixture.detectChanges();
  const cmp = fixture.componentInstance as Record<string, any>;
  return { fixture, cmp, close, http: TestBed.inject(HttpTestingController), text: () => fixture.nativeElement.textContent as string };
}

const reserva: Reserva = {
  id: 5, estado: 'REALIZADA', tema: 'Límites', fecha: '2026-12-07', horaInicio: '10:00', horaFin: '11:00', modalidad: 'VIRTUAL',
  curso: { id: 1, codigo: 'MAT', nombre: 'Matemática' }, tutor: { id: 4, nombreCompleto: 'Luis Tutor', especialidad: 'x' }, createdAt: '',
};
const alumno = { id: 7, codigo: 'A001', nombreCompleto: 'Ana Alumna', carrera: 'Sistemas', ciclo: 3 };

describe('Diálogos', () => {
  beforeEach(() => localStorage.clear());

  it('ConfirmDialog muestra título y mensaje', () => {
    const { text } = abrir(ConfirmDialog, { titulo: 'Cancelar reserva', mensaje: 'Seguro?' });
    expect(text()).toContain('Cancelar reserva');
  });

  it('UsuarioDialog (HU02) registra un tutor con su perfil', () => {
    const { cmp, http, close } = abrir(UsuarioDialog, null);
    cmp['form'].patchValue({
      nombres: 'Luis', apellidos: 'Rojas', email: 'luis@h.pe', password: 'Tutor2026', rol: 'TUTOR',
      tutor: { especialidad: 'Física', maxHorasSemana: 12 },
    });
    cmp['guardar']();
    const req = expectUrl(http, 'POST', `${API}/usuarios`);
    expect(req.request.body).toMatchObject({ rol: 'TUTOR', alumno: null, tutor: { especialidad: 'Física', maxHorasSemana: 12 } });
    req.flush({ id: 1 });
    expect(close).toHaveBeenCalledWith({ id: 1 });
  });

  it('UsuarioDialog (HU02) edita sin enviar rol ni contraseña', () => {
    const u = { id: 2, nombres: 'Ana', apellidos: 'P', email: 'a@h.pe', rol: 'COORDINADOR', alumno: null, tutor: null } as unknown as Usuario;
    const { cmp, http } = abrir(UsuarioDialog, u);
    cmp['guardar']();
    const req = expectUrl(http, 'PUT', `${API}/usuarios/2`);
    expect(req.request.body.password).toBeUndefined();
    expect(req.request.body.rol).toBeUndefined();
  });

  it('UsuarioDialog no envía datos inválidos', () => {
    const { cmp, http } = abrir(UsuarioDialog, null);
    cmp['form'].patchValue({ nombres: 'x', apellidos: 'y', email: 'malo', password: 'corta' });
    cmp['guardar']();
    http.expectNone(`${API}/usuarios`);
  });

  it('PasswordDialog exige letras y números', () => {
    const { cmp, http, close } = abrir(PasswordDialog, { id: 3, nombreCompleto: 'X', email: 'x' });
    cmp['password'].setValue('solotexto');
    cmp['guardar']();
    http.expectNone(`${API}/usuarios/3/password`);
    cmp['password'].setValue('Nueva2026');
    cmp['guardar']();
    expectUrl(http, 'PATCH', `${API}/usuarios/3/password`).flush(null);
    expect(close).toHaveBeenCalledWith(true);
  });

  it('CursoDialog (HU04) registra un curso', () => {
    const { cmp, http } = abrir(CursoDialog, null);
    cmp['form'].setValue({ codigo: 'FIS-1', nombre: 'Física', descripcion: '' });
    cmp['guardar']();
    expect(expectUrl(http, 'POST', `${API}/cursos`).request.body).toEqual({ codigo: 'FIS-1', nombre: 'Física', descripcion: null });
  });

  it('ReservarDialog (HU07) envía el tema', () => {
    const bloque = { id: 9, fecha: '2026-12-10', horaInicio: '10:00', horaFin: '11:00', modalidad: 'VIRTUAL', tutor: reserva.tutor };
    const { cmp, http, text } = abrir(ReservarDialog, { bloque, curso: { id: 1, nombre: 'Matemática' } });
    expect(text()).toContain('Luis Tutor');
    cmp['tema'].setValue('Derivadas');
    cmp['confirmar']();
    expect(expectUrl(http, 'POST', `${API}/reservas`).request.body).toEqual({ disponibilidadId: 9, cursoId: 1, tema: 'Derivadas' });
  });

  it('ReprogramarDialog (HU08) busca horarios del mismo tutor y reprograma', () => {
    const { cmp, http, fixture } = abrir(ReprogramarDialog, { ...reserva, estado: 'RESERVADA' });
    const buscar = expectUrl(http, 'GET', `${API}/disponibilidades`);
    expect(buscar.request.params.get('tutorId')).toBe('4');
    buscar.flush([{ id: 11, fecha: '2026-12-11', horaInicio: '09:00', horaFin: '10:00', modalidad: 'VIRTUAL', tutor: reserva.tutor }]);
    fixture.detectChanges();
    cmp['elegido'].set(11);
    cmp['confirmar']();
    expect(expectUrl(http, 'PATCH', `${API}/reservas/5/reprogramar`).request.body).toEqual({ disponibilidadId: 11 });
  });

  it('EvaluarDialog (HU16) envía la puntuación', () => {
    const { cmp, http, close } = abrir(EvaluarDialog, reserva);
    cmp['puntuacion'].set(4);
    cmp['enviar']();
    expectUrl(http, 'POST', `${API}/sesiones/5/evaluacion`).flush({}, { status: 409, statusText: 'Conflict' });
    expect(close).toHaveBeenCalledWith(null);
  });

  it('ObservacionesDialog (HU11) lista y registra observaciones', () => {
    const sesion = { ...reserva, estado: 'REALIZADA', alumno, asistencia: null, puedeRegistrarAsistencia: false } as unknown as SesionAgenda;
    const { cmp, http, fixture, text } = abrir(ObservacionesDialog, sesion);
    expectUrl(http, 'GET', `${API}/sesiones/5/observaciones`).flush([
      { id: 1, sesionId: 5, contenido: 'Domina límites', recomendacion: null, createdAt: '2026-12-07T11:00:00' },
    ]);
    fixture.detectChanges();
    expect(text()).toContain('Domina límites');
    cmp['form'].setValue({ contenido: 'Repasar derivadas', recomendacion: '' });
    cmp['guardar']();
    expect(expectUrl(http, 'POST', `${API}/sesiones/5/observaciones`).request.body).toEqual({ contenido: 'Repasar derivadas', recomendacion: null });
  });

  it('AlertaDialog (HU13): el tutor elige entre los alumnos de su agenda', () => {
    loginComo('TUTOR');
    const { cmp, http } = abrir(AlertaDialog, null);
    expectUrl(http, 'GET', `${API}/agenda`).flush([{ alumno }, { alumno }]);
    expect(cmp['alumnos']()).toEqual([alumno]);
    cmp['form'].setValue({ alumnoId: 7, motivo: 'BAJO_RENDIMIENTO', descripcion: '' });
    cmp['guardar']();
    expect(expectUrl(http, 'POST', `${API}/alertas`).request.body).toEqual({ alumnoId: 7, motivo: 'BAJO_RENDIMIENTO', descripcion: null });
  });

  it('AlertaDialog (HU13): el coordinador elige entre los alumnos activos', () => {
    loginComo('COORDINADOR');
    const { cmp, http } = abrir(AlertaDialog, null);
    const req = expectUrl(http, 'GET', `${API}/usuarios`);
    expect(req.request.params.get('rol')).toBe('ALUMNO');
    req.flush([{ nombreCompleto: 'Ana Alumna', alumno: { id: 7, codigo: 'A001', carrera: 'Sistemas', ciclo: 3 } }]);
    expect(cmp['alumnos']()[0].id).toBe(7);
  });
});
