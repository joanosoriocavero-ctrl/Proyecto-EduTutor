package edu.upc.sistemas.edututor.tracking.application.internal.commandservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.AlumnoInfo;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import edu.upc.sistemas.edututor.support.MutableClock;
import edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.tracking.domain.model.aggregates.AlertaRiesgo;
import edu.upc.sistemas.edututor.tracking.domain.model.commands.CrearAlertaManualCommand;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.EstadoAlerta;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.OrigenAlerta;
import edu.upc.sistemas.edututor.tracking.infrastructure.persistence.jpa.repositories.AlertaRiesgoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * HU13 - Alertas manuales y automáticas; HU14 - cambio de estado.
 */
@ExtendWith(MockitoExtension.class)
class AlertaRiesgoCommandServiceTest {

    static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 9, 10, 0);

    @Mock AlertaRiesgoRepository repository;
    @Mock ExternalAcademicService externalAcademicService;
    AlertaRiesgoCommandService service;

    @BeforeEach
    void setUp() {
        service = new AlertaRiesgoCommandService(repository, externalAcademicService,
                new MutableClock(AHORA, ZoneId.of("America/Lima")));
    }

    private void alumnoExiste() {
        when(externalAcademicService.fetchAlumno(5L)).thenReturn(Optional.of(
                new AlumnoInfo(5L, 50L, "A001", "Ana Pérez", "ana@x.pe", "Computación", 3, true)));
    }

    @Test
    void manual_creaAlertaAbierta() {
        alumnoExiste();
        when(repository.save(any(AlertaRiesgo.class))).thenAnswer(inv -> inv.getArgument(0));

        AlertaRiesgo a = service.handle(new CrearAlertaManualCommand(5L, "bajo rendimiento", "Notas bajas"));

        assertThat(a.getEstado()).isEqualTo(EstadoAlerta.ABIERTA);
        assertThat(a.getOrigen()).isEqualTo(OrigenAlerta.MANUAL);
        assertThat(a.getMotivo()).isEqualTo("BAJO_RENDIMIENTO");
        assertThat(a.getCreatedAt()).isEqualTo(AHORA);
    }

    @Test
    void manual_alumnoInexistente_lanzaNotFound() {
        when(externalAcademicService.fetchAlumno(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.handle(new CrearAlertaManualCommand(9L, "X", null)))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void manual_conAlertaActivaDelMismoMotivo_lanzaConflict() {
        alumnoExiste();
        when(repository.existsByAlumnoIdAndMotivoAndEstadoIn(eq(5L), eq("BAJO_RENDIMIENTO"), any())).thenReturn(true);

        assertThatThrownBy(() -> service.handle(new CrearAlertaManualCommand(5L, "Bajo rendimiento", null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void automatica_menosDe3Inasistencias_noCreaAlerta() {
        assertThat(service.evaluarInasistencias(5L, 2)).isEmpty();
        verifyNoInteractions(repository);
    }

    @Test
    void automatica_terceraInasistencia_creaAlertaAutomatica() {
        when(repository.save(any(AlertaRiesgo.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<AlertaRiesgo> a = service.evaluarInasistencias(5L, 3);

        assertThat(a).isPresent();
        assertThat(a.get().getOrigen()).isEqualTo(OrigenAlerta.AUTOMATICA);
        assertThat(a.get().getMotivo()).isEqualTo("INASISTENCIA");
    }

    @Test
    void automatica_conAlertaActivaPorInasistencia_noDuplica() {
        when(repository.existsByAlumnoIdAndMotivoAndEstadoIn(eq(5L), eq("INASISTENCIA"), any())).thenReturn(true);

        assertThat(service.evaluarInasistencias(5L, 4)).isEmpty();
        verify(repository, never()).save(any());
    }

    @Test
    void cambiarEstado_actualizaAlerta() {
        AlertaRiesgo alerta = AlertaRiesgo.manual(5L, "X", null, AHORA.minusDays(1));
        when(repository.findById(7L)).thenReturn(Optional.of(alerta));
        when(repository.save(alerta)).thenReturn(alerta);

        assertThat(service.cambiarEstado(7L, EstadoAlerta.CERRADA).getEstado()).isEqualTo(EstadoAlerta.CERRADA);
    }

    @Test
    void cambiarEstado_alertaInexistente_lanzaNotFound() {
        when(repository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.cambiarEstado(7L, EstadoAlerta.CERRADA))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
