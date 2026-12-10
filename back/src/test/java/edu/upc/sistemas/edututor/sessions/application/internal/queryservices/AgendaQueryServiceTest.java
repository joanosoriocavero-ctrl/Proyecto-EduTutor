package edu.upc.sistemas.edututor.sessions.application.internal.queryservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.AlumnoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.CursoInfo;
import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalSchedulingService;
import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Asistencia;
import edu.upc.sistemas.edututor.sessions.domain.model.valueobjects.EstadoAsistencia;
import edu.upc.sistemas.edututor.sessions.infrastructure.persistence.jpa.repositories.AsistenciaRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import edu.upc.sistemas.edututor.support.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

/** HU09 - Agenda del tutor: rango por defecto, filtro de estado y ventana para registrar asistencia. */
class AgendaQueryServiceTest {

    static final long TUTOR_ID = 3L;
    static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 9, 12, 0);

    ExternalSchedulingService scheduling = mock(ExternalSchedulingService.class);
    ExternalAcademicService academic = mock(ExternalAcademicService.class);
    AsistenciaRepository asistenciaRepository = mock(AsistenciaRepository.class);
    MutableClock clock = new MutableClock(AHORA, ZoneId.of("America/Lima"));
    AgendaQueryService service = new AgendaQueryService(scheduling, academic, asistenciaRepository, clock);

    private static SesionInfo sesion(long id, String estado, LocalDateTime inicio) {
        return new SesionInfo(id, id + 100, TUTOR_ID, 5L, 7L, "Tema", estado, inicio.toLocalDate(),
                inicio.toLocalTime(), inicio.toLocalTime().plusHours(1), "VIRTUAL");
    }

    @BeforeEach
    void setUp() {
        when(academic.fetchAlumnos(anyCollection())).thenReturn(Map.of(5L,
                new AlumnoInfo(5L, 50L, "A001", "Ana Pérez", "ana@x.pe", "Computación", 3, true)));
        when(academic.fetchCursos(anyCollection())).thenReturn(Map.of(7L, new CursoInfo(7L, "MAT1", "Mate", true)));
        when(asistenciaRepository.findBySesionIdIn(anyCollection())).thenReturn(List.of());
    }

    @Test
    void sinFechas_usaHoyYSieteDias() {
        when(scheduling.sesionesDelTutor(TUTOR_ID, LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 16)))
                .thenReturn(List.of());

        assertThat(service.findByTutor(TUTOR_ID, null, null, null)).isEmpty();
        verifyNoInteractions(academic);
    }

    @Test
    void conDesde_calculaHastaDesdeEsaFecha() {
        LocalDate desde = LocalDate.of(2026, 12, 20);
        when(scheduling.sesionesDelTutor(TUTOR_ID, desde, desde.plusDays(7))).thenReturn(List.of());

        service.findByTutor(TUTOR_ID, desde, null, null);

        verify(scheduling).sesionesDelTutor(TUTOR_ID, desde, LocalDate.of(2026, 12, 27));
    }

    @Test
    void filtraPorEstadoSinDistinguirMayusculasYMarcaQuienPuedeRegistrar() {
        var enCurso = sesion(1L, "RESERVADA", AHORA.minusMinutes(30));
        var futura = sesion(2L, "RESERVADA", AHORA.plusHours(2));
        var vencida = sesion(3L, "RESERVADA", AHORA.minusHours(49));
        var cancelada = sesion(4L, "CANCELADA", AHORA.minusMinutes(10));
        LocalDate desde = LocalDate.of(2026, 12, 1), hasta = LocalDate.of(2026, 12, 31);
        when(scheduling.sesionesDelTutor(TUTOR_ID, desde, hasta)).thenReturn(List.of(enCurso, futura, vencida, cancelada));

        var agenda = service.findByTutor(TUTOR_ID, desde, hasta, "reservada");

        assertThat(agenda).extracting(a -> a.sesion().id()).containsExactly(1L, 2L, 3L);
        assertThat(agenda).extracting(AgendaQueryService.SesionAgenda::puedeRegistrarAsistencia)
                .containsExactly(true, false, false);
        assertThat(agenda.get(0).alumno().nombreCompleto()).isEqualTo("Ana Pérez");
        assertThat(agenda.get(0).curso().codigo()).isEqualTo("MAT1");
    }

    @Test
    void sesionConAsistencia_noPermiteRegistrarDeNuevo() {
        var s = sesion(1L, "RESERVADA", AHORA.minusMinutes(30));
        when(scheduling.getSesion(1L)).thenReturn(s);
        var asistencia = new Asistencia(1L, EstadoAsistencia.ASISTIO, AHORA.minusMinutes(20));
        when(asistenciaRepository.findBySesionIdIn(anyCollection())).thenReturn(List.of(asistencia));

        var detalle = service.findByIdForTutor(1L, TUTOR_ID);

        assertThat(detalle.asistencia()).isSameAs(asistencia);
        assertThat(detalle.puedeRegistrarAsistencia()).isFalse();
    }

    @Test
    void sesionDeOtroTutor_lanzaForbidden() {
        when(scheduling.getSesion(1L)).thenReturn(sesion(1L, "RESERVADA", AHORA));

        assertThatThrownBy(() -> service.findByIdForTutor(1L, 99L)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.findAsistencia(1L, 99L)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void findAsistencia_devuelveLaRegistrada() {
        when(scheduling.getSesion(1L)).thenReturn(sesion(1L, "REALIZADA", AHORA.minusHours(1)));
        var asistencia = new Asistencia(1L, EstadoAsistencia.TARDANZA, AHORA.minusMinutes(50));
        when(asistenciaRepository.findBySesionId(1L)).thenReturn(Optional.of(asistencia));

        assertThat(service.findAsistencia(1L, TUTOR_ID)).isSameAs(asistencia);
    }

    @Test
    void findAsistencia_sinRegistro_lanzaNotFound() {
        when(scheduling.getSesion(1L)).thenReturn(sesion(1L, "RESERVADA", AHORA.plusHours(1)));
        when(asistenciaRepository.findBySesionId(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findAsistencia(1L, TUTOR_ID)).isInstanceOf(ResourceNotFoundException.class);
    }
}
