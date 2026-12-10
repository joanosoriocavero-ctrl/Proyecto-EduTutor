package edu.upc.sistemas.edututor.scheduling.application.internal.commandservices;

import edu.upc.sistemas.edututor.scheduling.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.Disponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.SesionTutoria;
import edu.upc.sistemas.edututor.scheduling.domain.model.commands.CancelarReservaCommand;
import edu.upc.sistemas.edututor.scheduling.domain.model.commands.ReprogramarReservaCommand;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoDisponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoSesion;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.Modalidad;
import edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories.DisponibilidadRepository;
import edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories.SesionTutoriaRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ForbiddenException;
import edu.upc.sistemas.edututor.support.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * HU08 - Cancelar o reprogramar reserva.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReservaCancelacionTest {

    static final ZoneId LIMA = ZoneId.of("America/Lima");
    static final LocalDate DIA = LocalDate.of(2026, 12, 10);

    @Mock SesionTutoriaRepository sesionRepository;
    @Mock DisponibilidadRepository disponibilidadRepository;
    @Mock ExternalAcademicService externalAcademicService;
    MutableClock clock;
    ReservaCommandService service;
    Disponibilidad bloque;
    SesionTutoria sesion;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(LocalDateTime.of(2026, 12, 8, 9, 0), LIMA);
        service = new ReservaCommandService(sesionRepository, disponibilidadRepository, externalAcademicService, clock);
        bloque = bloque(20L, 1L, "10:00", "11:00");
        bloque.reservar();
        sesion = new SesionTutoria(20L, 5L, 3L, "Derivadas");
        ReflectionTestUtils.setField(sesion, "id", 30L);
        when(sesionRepository.findById(30L)).thenReturn(Optional.of(sesion));
        when(sesionRepository.save(any(SesionTutoria.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Disponibilidad bloque(Long id, Long tutorId, String inicio, String fin) {
        Disponibilidad d = new Disponibilidad(tutorId, DIA, LocalTime.parse(inicio), LocalTime.parse(fin),
                Modalidad.VIRTUAL);
        ReflectionTestUtils.setField(d, "id", id);
        when(disponibilidadRepository.findById(id)).thenReturn(Optional.of(d));
        return d;
    }

    @Test
    void cancelar_con24HorasOMas_quedaCanceladaYLiberaBloque() {
        SesionTutoria s = service.handle(new CancelarReservaCommand(5L, 30L));

        assertThat(s.getEstado()).isEqualTo(EstadoSesion.CANCELADA);
        assertThat(bloque.getEstado()).isEqualTo(EstadoDisponibilidad.LIBRE);
    }

    @Test
    void cancelar_conMenosDe24Horas_quedaCanceladaTardia() {
        clock.set(LocalDateTime.of(2026, 12, 9, 12, 0));

        SesionTutoria s = service.handle(new CancelarReservaCommand(5L, 30L));

        assertThat(s.getEstado()).isEqualTo(EstadoSesion.CANCELADA_TARDIA);
        assertThat(bloque.getEstado()).isEqualTo(EstadoDisponibilidad.LIBRE);
    }

    @Test
    void cancelar_sesionYaIniciada_lanzaBusinessRule() {
        clock.set(LocalDateTime.of(2026, 12, 10, 10, 15));

        assertThatThrownBy(() -> service.handle(new CancelarReservaCommand(5L, 30L)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cancelar_reservaDeOtroAlumno_lanzaForbidden() {
        assertThatThrownBy(() -> service.handle(new CancelarReservaCommand(99L, 30L)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void cancelarDosVeces_lanzaBusinessRule() {
        service.handle(new CancelarReservaCommand(5L, 30L));

        assertThatThrownBy(() -> service.handle(new CancelarReservaCommand(5L, 30L)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void reprogramar_aBloqueLibreDelMismoTutor_ocupaNuevoYLiberaAnterior() {
        Disponibilidad nuevo = bloque(21L, 1L, "15:00", "16:00");

        SesionTutoria s = service.handle(new ReprogramarReservaCommand(5L, 30L, 21L));

        assertThat(s.getDisponibilidadId()).isEqualTo(21L);
        assertThat(s.getEstado()).isEqualTo(EstadoSesion.RESERVADA);
        assertThat(nuevo.getEstado()).isEqualTo(EstadoDisponibilidad.RESERVADO);
        assertThat(bloque.getEstado()).isEqualTo(EstadoDisponibilidad.LIBRE);
        verify(disponibilidadRepository).saveAndFlush(nuevo);
    }

    @Test
    void reprogramar_aBloqueDeOtroTutor_lanzaBusinessRule() {
        bloque(22L, 2L, "15:00", "16:00");

        assertThatThrownBy(() -> service.handle(new ReprogramarReservaCommand(5L, 30L, 22L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("mismo tutor");
        assertThat(bloque.getEstado()).isEqualTo(EstadoDisponibilidad.RESERVADO);
    }

    @Test
    void reprogramar_aBloqueOcupado_lanzaConflict() {
        bloque(21L, 1L, "15:00", "16:00").reservar();

        assertThatThrownBy(() -> service.handle(new ReprogramarReservaCommand(5L, 30L, 21L)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void reprogramar_conCruceDelAlumno_lanzaConflict() {
        bloque(21L, 1L, "15:00", "16:00");
        when(sesionRepository.existeCruce(any(), any(), any(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.handle(new ReprogramarReservaCommand(5L, 30L, 21L)))
                .isInstanceOf(ConflictException.class);
        assertThat(sesion.getDisponibilidadId()).isEqualTo(20L);
    }

    @Test
    void desactivarAlumno_cancelaSoloReservasQueNoEmpiezan() {
        SesionTutoria pasada = new SesionTutoria(19L, 5L, 3L, "Ya empezó");
        Disponibilidad bloquePasado = new Disponibilidad(1L, LocalDate.of(2026, 12, 8), LocalTime.of(8, 0),
                LocalTime.of(9, 0), Modalidad.VIRTUAL);
        bloquePasado.reservar();
        when(disponibilidadRepository.findById(19L)).thenReturn(Optional.of(bloquePasado));
        when(sesionRepository.findByAlumnoIdAndEstado(5L, EstadoSesion.RESERVADA)).thenReturn(java.util.List.of(sesion, pasada));

        int canceladas = service.cancelarReservasFuturasDelAlumno(5L);

        assertThat(canceladas).isEqualTo(1);
        assertThat(sesion.getEstado()).isEqualTo(EstadoSesion.CANCELADA);
        assertThat(bloque.getEstado()).isEqualTo(EstadoDisponibilidad.LIBRE);
        assertThat(pasada.getEstado()).isEqualTo(EstadoSesion.RESERVADA);
    }

    @Test
    void desactivarTutor_cancelaSesionesYBloqueaSusBloquesFuturos() {
        Disponibilidad libre = bloque(21L, 1L, "15:00", "16:00");
        when(disponibilidadRepository.findByTutorIdAndFechaGreaterThanEqual(1L, LocalDate.of(2026, 12, 8)))
                .thenReturn(java.util.List.of(bloque, libre));
        when(sesionRepository.findByDisponibilidadIdInAndEstado(any(), any())).thenReturn(java.util.List.of(sesion));

        int canceladas = service.cancelarAgendaFuturaDelTutor(1L);

        assertThat(canceladas).isEqualTo(1);
        assertThat(sesion.getEstado()).isEqualTo(EstadoSesion.CANCELADA);
        assertThat(bloque.getEstado()).isEqualTo(EstadoDisponibilidad.BLOQUEADO);
        assertThat(libre.getEstado()).isEqualTo(EstadoDisponibilidad.BLOQUEADO);
    }

    @Test
    void desactivarTutorSinBloquesFuturos_noHaceNada() {
        assertThat(service.cancelarAgendaFuturaDelTutor(1L)).isZero();
    }

    @Test
    void reprogramar_sesionCancelada_lanzaBusinessRule() {
        sesion.cancelar(false);
        bloque(21L, 1L, "15:00", "16:00");

        assertThatThrownBy(() -> service.handle(new ReprogramarReservaCommand(5L, 30L, 21L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Solo se reprograman sesiones reservadas");
    }

    @Test
    void reprogramar_sesionQueYaEmpezo_lanzaBusinessRule() {
        clock.set(LocalDateTime.of(2026, 12, 10, 10, 15));
        Disponibilidad nuevo = bloque(21L, 1L, "15:00", "16:00");

        assertThatThrownBy(() -> service.handle(new ReprogramarReservaCommand(5L, 30L, 21L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("No se puede reprogramar una sesión que ya empezó");
        assertThat(nuevo.getEstado()).isEqualTo(EstadoDisponibilidad.LIBRE);
    }
}
