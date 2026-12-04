package edu.upc.sistemas.edututor.scheduling.application.internal.commandservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.scheduling.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.Disponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.commands.RegistrarDisponibilidadCommand;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.Modalidad;
import edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories.DisponibilidadRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.support.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DisponibilidadCommandServiceTest {

    // Lunes 7 de diciembre de 2026, 08:00
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 7, 8, 0);
    private static final LocalDate MIERCOLES = LocalDate.of(2026, 12, 9);

    @Mock DisponibilidadRepository disponibilidadRepository;
    @Mock ExternalAcademicService externalAcademicService;
    DisponibilidadCommandService service;

    @BeforeEach
    void setUp() {
        service = new DisponibilidadCommandService(disponibilidadRepository, externalAcademicService,
                new MutableClock(AHORA, ZoneId.of("America/Lima")));
    }

    private void tutorConMaxHoras(int horas) {
        when(externalAcademicService.fetchTutor(1L)).thenReturn(Optional.of(
                new TutorInfo(1L, 10L, "Luis Ramos", "luis@x.pe", "Matemática", horas, true, Set.of(1L))));
    }

    private RegistrarDisponibilidadCommand cmd(LocalDate fecha, String inicio, String fin) {
        return new RegistrarDisponibilidadCommand(1L, fecha, LocalTime.parse(inicio), LocalTime.parse(fin),
                Modalidad.PRESENCIAL);
    }

    @Test
    void registrar_bloqueValido_loGuarda() {
        tutorConMaxHoras(10);
        when(disponibilidadRepository.findByTutorIdAndFechaBetweenAndEstadoNot(eq(1L), eq(LocalDate.of(2026, 12, 7)),
                eq(LocalDate.of(2026, 12, 13)), any())).thenReturn(List.of());
        when(disponibilidadRepository.save(any(Disponibilidad.class))).thenAnswer(inv -> inv.getArgument(0));

        Disponibilidad d = service.handle(cmd(MIERCOLES, "10:00", "11:00"));

        assertThat(d.esLibre()).isTrue();
        assertThat(d.duracionMinutos()).isEqualTo(60);
    }

    @Test
    void registrar_enElPasado_lanzaBusinessRule() {
        tutorConMaxHoras(10);

        assertThatThrownBy(() -> service.handle(cmd(LocalDate.of(2026, 12, 7), "07:00", "07:45")))
                .isInstanceOf(BusinessRuleException.class);
        verify(disponibilidadRepository, never()).save(any());
    }

    @Test
    void registrar_conTraslape_lanzaConflict() {
        tutorConMaxHoras(10);
        var existente = new Disponibilidad(1L, MIERCOLES, LocalTime.of(10, 0), LocalTime.of(11, 0), Modalidad.VIRTUAL);
        when(disponibilidadRepository.findByTutorIdAndFechaBetweenAndEstadoNot(any(), any(), any(), any()))
                .thenReturn(List.of(existente));

        assertThatThrownBy(() -> service.handle(cmd(MIERCOLES, "10:30", "11:30")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void registrar_superaHorasSemanales_lanzaBusinessRule() {
        tutorConMaxHoras(2);
        var existente = new Disponibilidad(1L, MIERCOLES, LocalTime.of(8, 0), LocalTime.of(9, 30), Modalidad.VIRTUAL);
        when(disponibilidadRepository.findByTutorIdAndFechaBetweenAndEstadoNot(any(), any(), any(), any()))
                .thenReturn(List.of(existente));

        assertThatThrownBy(() -> service.handle(cmd(MIERCOLES, "10:00", "11:00")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("2 horas");
    }

    @Test
    void eliminar_bloqueDeOtroTutor_lanzaForbidden() {
        var ajeno = new Disponibilidad(2L, MIERCOLES, LocalTime.of(10, 0), LocalTime.of(11, 0), Modalidad.VIRTUAL);
        ReflectionTestUtils.setField(ajeno, "id", 5L);
        when(disponibilidadRepository.findById(5L)).thenReturn(Optional.of(ajeno));

        assertThatThrownBy(() -> service.eliminar(1L, 5L)).isInstanceOf(ForbiddenException.class);
    }
}
