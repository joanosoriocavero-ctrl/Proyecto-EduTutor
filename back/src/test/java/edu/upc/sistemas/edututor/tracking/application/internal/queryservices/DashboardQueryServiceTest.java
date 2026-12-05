package edu.upc.sistemas.edututor.tracking.application.internal.queryservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.support.MutableClock;
import edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl.ExternalSchedulingService;
import edu.upc.sistemas.edututor.tracking.application.internal.queryservices.DashboardQueryService.Dashboard;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.AlertaRiesgo;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.EvaluacionSesion;
import edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories.AlertaRiesgoRepository;
import edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories.EvaluacionSesionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * HU15 - Dashboard de indicadores.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DashboardQueryServiceTest {

    static final LocalDate HOY = LocalDate.of(2026, 12, 20);
    static final LocalDateTime AHORA = HOY.atTime(9, 0);

    @Mock ExternalSchedulingService externalSchedulingService;
    @Mock ExternalAcademicService externalAcademicService;
    @Mock EvaluacionSesionRepository evaluacionRepository;
    @Mock AlertaRiesgoRepository alertaRepository;
    DashboardQueryService service;

    @BeforeEach
    void setUp() {
        service = new DashboardQueryService(externalSchedulingService, externalAcademicService, evaluacionRepository,
                alertaRepository, new MutableClock(AHORA, ZoneId.of("America/Lima")));
    }

    private static SesionInfo sesion(Long id, Long tutorId, String estado, String inicio, String fin) {
        return new SesionInfo(id, id + 100, tutorId, 5L, 3L, "T", estado, LocalDate.of(2026, 12, 10),
                LocalTime.parse(inicio), LocalTime.parse(fin), "VIRTUAL");
    }

    @Test
    void calculaIndicadoresDelRango() {
        when(externalSchedulingService.sesionesEntre(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15)))
                .thenReturn(List.of(
                        sesion(1L, 1L, "REALIZADA", "10:00", "11:00"),
                        sesion(2L, 1L, "REALIZADA", "12:00", "13:30"),
                        sesion(3L, 2L, "REALIZADA", "10:00", "10:30"),
                        sesion(4L, 2L, "NO_ASISTIO", "11:00", "12:00"),
                        sesion(5L, 2L, "RESERVADA", "15:00", "16:00"),
                        sesion(6L, 1L, "CANCELADA", "16:00", "17:00"),
                        sesion(7L, 1L, "CANCELADA_TARDIA", "17:00", "18:00")));
        when(evaluacionRepository.findBySesionIdIn(any())).thenReturn(List.of(
                new EvaluacionSesion(1L, 5, null, AHORA), new EvaluacionSesion(2L, 4, null, AHORA)));
        when(alertaRepository.findByEstadoIn(any())).thenReturn(List.of(
                AlertaRiesgo.manual(5L, "A", null, AHORA), AlertaRiesgo.manual(5L, "B", null, AHORA),
                AlertaRiesgo.manual(6L, "A", null, AHORA)));
        when(externalAcademicService.fetchTutores(any())).thenReturn(Map.of(
                1L, new TutorInfo(1L, 10L, "Luis Ramos", "l@x.pe", "Mat", 10, true, Set.of()),
                2L, new TutorInfo(2L, 11L, "Rosa Vega", "r@x.pe", "Fís", 10, true, Set.of())));

        Dashboard d = service.obtener(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15));

        assertThat(d.sesionesProgramadas()).isEqualTo(5);
        assertThat(d.sesionesRealizadas()).isEqualTo(3);
        assertThat(d.sesionesNoAsistio()).isEqualTo(1);
        assertThat(d.sesionesPendientes()).isEqualTo(1);
        assertThat(d.cancelaciones()).isEqualTo(1);
        assertThat(d.cancelacionesTardias()).isEqualTo(1);
        assertThat(d.tasaAsistencia()).isEqualTo(75.0);
        assertThat(d.satisfaccionPromedio()).isEqualTo(4.5);
        assertThat(d.totalEvaluaciones()).isEqualTo(2);
        assertThat(d.alertasActivas()).isEqualTo(3);
        assertThat(d.alumnosEnRiesgo()).isEqualTo(2);
        assertThat(d.horasTotales()).isEqualTo(3.0);
        assertThat(d.horasPorTutor()).hasSize(2);
        assertThat(d.horasPorTutor().get(0).nombreCompleto()).isEqualTo("Luis Ramos");
        assertThat(d.horasPorTutor().get(0).horas()).isEqualTo(2.5);
        assertThat(d.horasPorTutor().get(1).horas()).isEqualTo(0.5);
    }

    @Test
    void rangoSinSesiones_devuelveCeros() {
        when(externalSchedulingService.sesionesEntre(any(), any())).thenReturn(List.of());
        when(evaluacionRepository.findBySesionIdIn(any())).thenReturn(List.of());
        when(alertaRepository.findByEstadoIn(any())).thenReturn(List.of());

        Dashboard d = service.obtener(null, null);

        assertThat(d.desde()).isEqualTo(HOY.minusDays(30));
        assertThat(d.hasta()).isEqualTo(HOY);
        assertThat(d.sesionesProgramadas()).isZero();
        assertThat(d.tasaAsistencia()).isZero();
        assertThat(d.satisfaccionPromedio()).isZero();
        assertThat(d.horasPorTutor()).isEmpty();
    }

    @Test
    void desdePosteriorAHasta_lanzaBusinessRule() {
        assertThatThrownBy(() -> service.obtener(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1)))
                .isInstanceOf(BusinessRuleException.class);
    }
}
