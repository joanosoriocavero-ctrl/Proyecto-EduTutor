package edu.upc.sistemas.edututor.sessions.application.internal.queryservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.AlumnoInfo;
import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.sessions.application.internal.outboundservices.acl.ExternalSchedulingService;
import edu.upc.sistemas.edututor.sessions.application.internal.queryservices.HistorialQueryService.Historial;
import edu.upc.sistemas.edututor.sessions.application.internal.queryservices.HistorialQueryService.Solicitante;
import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Asistencia;
import edu.upc.sistemas.edututor.sessions.domain.model.aggregates.Observacion;
import edu.upc.sistemas.edututor.sessions.domain.model.valueobjects.EstadoAsistencia;
import edu.upc.sistemas.edututor.sessions.infrastructure.persistence.jpa.repositories.AsistenciaRepository;
import edu.upc.sistemas.edututor.sessions.infrastructure.persistence.jpa.repositories.ObservacionRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * HU12 - Historial de tutorías y control de acceso por rol.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class HistorialQueryServiceTest {

    @Mock ExternalSchedulingService externalSchedulingService;
    @Mock ExternalAcademicService externalAcademicService;
    @Mock AsistenciaRepository asistenciaRepository;
    @Mock ObservacionRepository observacionRepository;
    @InjectMocks HistorialQueryService service;

    private static SesionInfo sesion(Long id, Long tutorId, LocalDate fecha, String estado) {
        return new SesionInfo(id, id + 100, tutorId, 5L, 3L, "Tema " + id, estado, fecha, LocalTime.of(10, 0),
                LocalTime.of(11, 0), "VIRTUAL");
    }

    private void alumnoConSesiones() {
        when(externalAcademicService.fetchAlumno(5L)).thenReturn(Optional.of(
                new AlumnoInfo(5L, 50L, "A001", "Ana Pérez", "ana@x.pe", "Computación", 3, true)));
        when(externalSchedulingService.sesionesDelAlumno(5L)).thenReturn(List.of(
                sesion(31L, 1L, LocalDate.of(2026, 12, 9), "REALIZADA"),
                sesion(30L, 1L, LocalDate.of(2026, 12, 2), "NO_ASISTIO")));
        when(externalAcademicService.fetchTutores(any())).thenReturn(Map.of());
        when(externalAcademicService.fetchCursos(any())).thenReturn(Map.of());
        when(asistenciaRepository.findBySesionIdIn(any())).thenReturn(List.of(
                new Asistencia(31L, EstadoAsistencia.ASISTIO, LocalDateTime.of(2026, 12, 9, 10, 5))));
        when(observacionRepository.findBySesionIdInOrderByCreatedAtAsc(any())).thenReturn(List.of(
                new Observacion(31L, "Avanza bien", null, LocalDateTime.of(2026, 12, 9, 11, 5))));
    }

    @Test
    void alumnoConsultaSuHistorial_conAsistenciaYObservaciones() {
        alumnoConSesiones();

        Historial h = service.findByAlumno(5L, Solicitante.alumno(5L));

        assertThat(h.sesiones()).hasSize(2);
        assertThat(h.sesiones().get(0).sesion().id()).isEqualTo(31L);
        assertThat(h.sesiones().get(0).asistencia().getEstado()).isEqualTo(EstadoAsistencia.ASISTIO);
        assertThat(h.sesiones().get(0).observaciones()).hasSize(1);
        assertThat(h.sesiones().get(1).asistencia()).isNull();
        assertThat(h.sesiones().get(1).observaciones()).isEmpty();
    }

    @Test
    void alumnoConsultaHistorialAjeno_lanzaForbidden() {
        alumnoConSesiones();

        assertThatThrownBy(() -> service.findByAlumno(5L, Solicitante.alumno(6L)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void tutorQueAtendioAlAlumno_puedeVerHistorial() {
        alumnoConSesiones();

        assertThat(service.findByAlumno(5L, Solicitante.tutor(1L)).sesiones()).hasSize(2);
    }

    @Test
    void tutorQueNoAtendioAlAlumno_lanzaForbidden() {
        alumnoConSesiones();

        assertThatThrownBy(() -> service.findByAlumno(5L, Solicitante.tutor(2L)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void coordinador_veHistorialVacioSinErrores() {
        when(externalAcademicService.fetchAlumno(5L)).thenReturn(Optional.of(
                new AlumnoInfo(5L, 50L, "A001", "Ana Pérez", "ana@x.pe", "Computación", 3, true)));
        when(externalSchedulingService.sesionesDelAlumno(5L)).thenReturn(List.of());

        assertThat(service.findByAlumno(5L, Solicitante.coordinador()).sesiones()).isEmpty();
    }

    @Test
    void alumnoInexistente_lanzaNotFound() {
        when(externalAcademicService.fetchAlumno(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByAlumno(9L, Solicitante.coordinador()))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
