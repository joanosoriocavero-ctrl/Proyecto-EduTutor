package edu.upc.sistemas.edututor.tracking.application.internal.commandservices;

import edu.upc.sistemas.edututor.scheduling.interfaces.acl.SesionInfo;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.support.MutableClock;
import edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl.ExternalSchedulingService;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.EvaluacionSesion;
import edu.upc.sistemas.edututor.tracking.domain.model.commands.RegistrarEvaluacionCommand;
import edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories.EvaluacionSesionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * HU16 - Evaluar sesión de tutoría.
 */
@ExtendWith(MockitoExtension.class)
class EvaluacionSesionCommandServiceTest {

    static final ZoneId LIMA = ZoneId.of("America/Lima");

    @Mock EvaluacionSesionRepository repository;
    @Mock ExternalSchedulingService externalSchedulingService;
    MutableClock clock;
    EvaluacionSesionCommandService service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(LocalDateTime.of(2026, 12, 10, 9, 0), LIMA);
        service = new EvaluacionSesionCommandService(repository, externalSchedulingService, clock);
    }

    private void sesion(String estado) {
        when(externalSchedulingService.getSesion(30L)).thenReturn(new SesionInfo(30L, 20L, 1L, 5L, 3L, "Derivadas",
                estado, LocalDate.of(2026, 12, 9), LocalTime.of(10, 0), LocalTime.of(11, 0), "VIRTUAL"));
    }

    @Test
    void sesionRealizadaDentroDelPlazo_guardaEvaluacion() {
        sesion("REALIZADA");
        when(repository.save(any(EvaluacionSesion.class))).thenAnswer(inv -> inv.getArgument(0));

        EvaluacionSesion e = service.handle(new RegistrarEvaluacionCommand(5L, 30L, 5, " Muy clara "));

        assertThat(e.getPuntuacion()).isEqualTo((short) 5);
        assertThat(e.getComentario()).isEqualTo("Muy clara");
    }

    @Test
    void sesionDeOtroAlumno_lanzaForbidden() {
        sesion("REALIZADA");

        assertThatThrownBy(() -> service.handle(new RegistrarEvaluacionCommand(6L, 30L, 4, null)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void sesionNoRealizada_lanzaBusinessRule() {
        sesion("NO_ASISTIO");

        assertThatThrownBy(() -> service.handle(new RegistrarEvaluacionCommand(5L, 30L, 4, null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void sesionYaEvaluada_lanzaConflict() {
        sesion("REALIZADA");
        when(repository.existsBySesionId(30L)).thenReturn(true);

        assertThatThrownBy(() -> service.handle(new RegistrarEvaluacionCommand(5L, 30L, 4, null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void pasados7Dias_lanzaBusinessRule() {
        sesion("REALIZADA");
        clock.set(LocalDateTime.of(2026, 12, 16, 11, 1));

        assertThatThrownBy(() -> service.handle(new RegistrarEvaluacionCommand(5L, 30L, 4, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("7 días");
        verify(repository, never()).save(any());
    }

    @Test
    void puntuacionFueraDeRango_lanzaBusinessRule() {
        assertThatThrownBy(() -> new EvaluacionSesion(30L, 6, null, LocalDateTime.now()))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> new EvaluacionSesion(30L, 0, null, LocalDateTime.now()))
                .isInstanceOf(BusinessRuleException.class);
    }
}
