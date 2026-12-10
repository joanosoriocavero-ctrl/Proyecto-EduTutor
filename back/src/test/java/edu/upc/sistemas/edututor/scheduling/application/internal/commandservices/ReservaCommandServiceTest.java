package edu.upc.sistemas.edututor.scheduling.application.internal.commandservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.CursoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.scheduling.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.Disponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.SesionTutoria;
import edu.upc.sistemas.edututor.scheduling.domain.model.commands.ReservarSesionCommand;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoDisponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoSesion;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.Modalidad;
import edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories.DisponibilidadRepository;
import edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories.SesionTutoriaRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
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
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservaCommandServiceTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 7, 8, 0);

    @Mock SesionTutoriaRepository sesionRepository;
    @Mock DisponibilidadRepository disponibilidadRepository;
    @Mock ExternalAcademicService externalAcademicService;
    ReservaCommandService service;
    Disponibilidad bloque;

    @BeforeEach
    void setUp() {
        service = new ReservaCommandService(sesionRepository, disponibilidadRepository, externalAcademicService,
                new MutableClock(AHORA, ZoneId.of("America/Lima")));
        bloque = new Disponibilidad(1L, LocalDate.of(2026, 12, 9), LocalTime.of(10, 0), LocalTime.of(11, 0),
                Modalidad.VIRTUAL);
        ReflectionTestUtils.setField(bloque, "id", 20L);
        lenient().when(disponibilidadRepository.findById(20L)).thenReturn(Optional.of(bloque));
    }

    private void cursoYTutor(Set<Long> cursosDelTutor) {
        when(externalAcademicService.fetchCurso(3L)).thenReturn(Optional.of(new CursoInfo(3L, "MAT1", "Matemática", true)));
        when(externalAcademicService.fetchTutor(1L)).thenReturn(Optional.of(
                new TutorInfo(1L, 10L, "Luis Ramos", "l@x.pe", "Matemática", 10, true, cursosDelTutor)));
    }

    @Test
    void reservar_bloqueLibre_creaSesionYMarcaBloqueReservado() {
        cursoYTutor(Set.of(3L));
        when(sesionRepository.existeCruce(any(), any(), any(), any(), any())).thenReturn(false);
        when(sesionRepository.save(any(SesionTutoria.class))).thenAnswer(inv -> inv.getArgument(0));

        SesionTutoria s = service.handle(new ReservarSesionCommand(5L, 20L, 3L, "Derivadas"));

        assertThat(s.getEstado()).isEqualTo(EstadoSesion.RESERVADA);
        assertThat(s.getAlumnoId()).isEqualTo(5L);
        assertThat(bloque.getEstado()).isEqualTo(EstadoDisponibilidad.RESERVADO);
        verify(disponibilidadRepository).saveAndFlush(bloque);
    }

    @Test
    void reservar_bloqueYaReservado_lanzaConflict() {
        bloque.reservar();

        assertThatThrownBy(() -> service.handle(new ReservarSesionCommand(5L, 20L, 3L, "Derivadas")))
                .isInstanceOf(ConflictException.class);
        verify(sesionRepository, never()).save(any());
    }

    @Test
    void reservar_tutorNoDictaCurso_lanzaBusinessRule() {
        cursoYTutor(Set.of(99L));

        assertThatThrownBy(() -> service.handle(new ReservarSesionCommand(5L, 20L, 3L, "Derivadas")))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void reservar_alumnoConCruceDeHorario_lanzaConflict() {
        cursoYTutor(Set.of(3L));
        when(sesionRepository.existeCruce(any(), any(), any(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.handle(new ReservarSesionCommand(5L, 20L, 3L, "Derivadas")))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("otra sesión");
    }

    @Test
    void reservar_conMenosDe2HorasDeAnticipacion_lanzaBusinessRule() {
        service = new ReservaCommandService(sesionRepository, disponibilidadRepository, externalAcademicService,
                new MutableClock(LocalDateTime.of(2026, 12, 9, 8, 30), ZoneId.of("America/Lima")));

        assertThatThrownBy(() -> service.handle(new ReservarSesionCommand(5L, 20L, 3L, "Derivadas")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("2 horas");
    }

    @Test
    void reservar_conTresReservasEnLaSemana_lanzaLimiteSemanal() {
        cursoYTutor(Set.of(3L));
        when(sesionRepository.existeCruce(any(), any(), any(), any(), any())).thenReturn(false);
        when(sesionRepository.contarEnSemana(5L, EstadoSesion.RESERVADA, LocalDate.of(2026, 12, 7),
                LocalDate.of(2026, 12, 13))).thenReturn(3L);

        assertThatThrownBy(() -> service.handle(new ReservarSesionCommand(5L, 20L, 3L, "Derivadas")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Límite de 3 reservas semanales");
        verify(sesionRepository, never()).save(any());
    }

    @Test
    void reservar_cursoInactivo_lanzaBusinessRule() {
        when(externalAcademicService.fetchCurso(3L)).thenReturn(Optional.of(new CursoInfo(3L, "MAT1", "Matemática", false)));

        assertThatThrownBy(() -> service.handle(new ReservarSesionCommand(5L, 20L, 3L, "Derivadas")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("El curso no está activo");
    }

    @Test
    void reservar_tutorInactivo_lanzaBusinessRule() {
        when(externalAcademicService.fetchCurso(3L)).thenReturn(Optional.of(new CursoInfo(3L, "MAT1", "Matemática", true)));
        when(externalAcademicService.fetchTutor(1L)).thenReturn(Optional.of(
                new TutorInfo(1L, 10L, "Luis Ramos", "l@x.pe", "Matemática", 10, false, Set.of(3L))));

        assertThatThrownBy(() -> service.handle(new ReservarSesionCommand(5L, 20L, 3L, "Derivadas")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("El tutor no está activo");
    }

    @Test
    void reservar_horarioQueYaPaso_lanzaBusinessRule() {
        Disponibilidad pasado = new Disponibilidad(1L, LocalDate.of(2026, 12, 6), LocalTime.of(10, 0),
                LocalTime.of(11, 0), Modalidad.VIRTUAL);
        when(disponibilidadRepository.findById(21L)).thenReturn(Optional.of(pasado));

        assertThatThrownBy(() -> service.handle(new ReservarSesionCommand(5L, 21L, 3L, "Derivadas")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("No se puede reservar un horario que ya pasó");
        verifyNoInteractions(externalAcademicService);
    }
}
