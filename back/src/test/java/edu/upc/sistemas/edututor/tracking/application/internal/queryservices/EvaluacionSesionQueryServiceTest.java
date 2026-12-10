package edu.upc.sistemas.edututor.tracking.application.internal.queryservices;

import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl.ExternalSchedulingService;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.EvaluacionSesion;
import edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories.EvaluacionSesionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** HU16 - Consulta de la evaluación según quién la pide. */
class EvaluacionSesionQueryServiceTest {

    EvaluacionSesionRepository repository = mock(EvaluacionSesionRepository.class);
    ExternalSchedulingService scheduling = mock(ExternalSchedulingService.class);
    EvaluacionSesionQueryService service = new EvaluacionSesionQueryService(repository, scheduling);
    EvaluacionSesion evaluacion = new EvaluacionSesion(50L, 4, null, LocalDateTime.of(2026, 12, 8, 9, 0));

    @BeforeEach
    void setUp() {
        when(scheduling.getSesion(50L)).thenReturn(new SesionInfo(50L, 11L, 3L, 4L, 5L, "Tema", "REALIZADA",
                LocalDate.of(2026, 12, 7), LocalTime.of(10, 0), LocalTime.of(11, 0), "VIRTUAL"));
        when(repository.findBySesionId(50L)).thenReturn(Optional.of(evaluacion));
    }

    @Test
    void alumnoDeLaSesion_laVe() {
        assertThat(service.findBySesion(50L, 4L, null)).isSameAs(evaluacion);
    }

    @Test
    void otroAlumno_lanzaForbidden() {
        assertThatThrownBy(() -> service.findBySesion(50L, 8L, null)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void tutorDeLaSesion_laVe() {
        assertThat(service.findBySesion(50L, null, 3L)).isSameAs(evaluacion);
    }

    @Test
    void otroTutor_lanzaForbidden() {
        assertThatThrownBy(() -> service.findBySesion(50L, null, 9L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("La sesión no pertenece a su agenda");
    }

    @Test
    void sinEvaluar_lanzaNotFound() {
        when(repository.findBySesionId(50L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findBySesion(50L, null, null)).isInstanceOf(ResourceNotFoundException.class);
    }
}
