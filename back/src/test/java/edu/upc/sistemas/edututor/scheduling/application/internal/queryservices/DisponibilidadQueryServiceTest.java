package edu.upc.sistemas.edututor.scheduling.application.internal.queryservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.CursoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.scheduling.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.scheduling.domain.model.aggregates.Disponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoDisponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.Modalidad;
import edu.upc.sistemas.edututor.scheduling.infrastructure.persistence.jpa.repositories.DisponibilidadRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import edu.upc.sistemas.edututor.support.MutableClock;
import org.junit.jupiter.api.Test;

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
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

/** HU05 (mis bloques) y HU06 (buscar horarios libres). */
class DisponibilidadQueryServiceTest {

    static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 9, 12, 0);
    static final LocalDate HOY = AHORA.toLocalDate();

    DisponibilidadRepository repository = mock(DisponibilidadRepository.class);
    ExternalAcademicService academic = mock(ExternalAcademicService.class);
    DisponibilidadQueryService service = new DisponibilidadQueryService(repository, academic,
            new MutableClock(AHORA, ZoneId.of("America/Lima")));

    private static TutorInfo tutor(long id) {
        return new TutorInfo(id, id * 10, "Tutor " + id, "t" + id + "@x.pe", "Mate", 10, true, Set.of(5L));
    }

    private static Disponibilidad bloque(long tutorId, LocalDate fecha, int hora, Modalidad modalidad) {
        return new Disponibilidad(tutorId, fecha, LocalTime.of(hora, 0), LocalTime.of(hora + 1, 0), modalidad);
    }

    @Test
    void findByTutor_sinRango_usaHoyYTreintaDias() {
        service.findByTutor(3L, null, null);

        verify(repository).findByTutorIdAndFechaBetweenOrderByFechaAscHoraInicioAsc(3L, HOY, HOY.plusDays(30));
    }

    @Test
    void findByTutor_conRango_loRespeta() {
        LocalDate desde = LocalDate.of(2027, 1, 1), hasta = LocalDate.of(2027, 1, 5);

        service.findByTutor(3L, desde, hasta);

        verify(repository).findByTutorIdAndFechaBetweenOrderByFechaAscHoraInicioAsc(3L, desde, hasta);
    }

    @Test
    void buscar_cursoInexistente_lanzaNotFound() {
        when(academic.fetchCurso(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarLibres(9L, null, null, null))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void buscar_sinTutoresQueDictenElCurso_devuelveVacioSinConsultarBloques() {
        when(academic.fetchCurso(5L)).thenReturn(Optional.of(new CursoInfo(5L, "MAT1", "Mate", true)));
        when(academic.fetchTutoresActivosDelCurso(5L)).thenReturn(List.of(tutor(3L)));

        assertThat(service.buscarLibres(5L, null, null, 99L)).isEmpty();
        verify(repository, never()).findByTutorIdInAndEstadoAndFechaBetweenOrderByFechaAscHoraInicioAsc(
                anyCollection(), any(), any(), any());
    }

    @Test
    void buscar_sinFecha_excluyeBloquesQueYaEmpezaronYFiltraModalidad() {
        when(academic.fetchCurso(5L)).thenReturn(Optional.of(new CursoInfo(5L, "MAT1", "Mate", true)));
        when(academic.fetchTutoresActivosDelCurso(5L)).thenReturn(List.of(tutor(3L), tutor(4L)));
        var pasado = bloque(3L, HOY, 8, Modalidad.VIRTUAL);
        var virtual = bloque(3L, HOY, 15, Modalidad.VIRTUAL);
        var presencial = bloque(4L, HOY.plusDays(1), 10, Modalidad.PRESENCIAL);
        when(repository.findByTutorIdInAndEstadoAndFechaBetweenOrderByFechaAscHoraInicioAsc(
                Set.of(3L, 4L), EstadoDisponibilidad.LIBRE, HOY, HOY.plusDays(30)))
                .thenReturn(List.of(pasado, virtual, presencial));

        var todos = service.buscarLibres(5L, null, null, null);
        var soloVirtual = service.buscarLibres(5L, null, Modalidad.VIRTUAL, null);

        assertThat(todos).extracting(DisponibilidadQueryService.DisponibilidadConTutor::disponibilidad)
                .containsExactly(virtual, presencial);
        assertThat(todos.get(1).tutor().id()).isEqualTo(4L);
        assertThat(soloVirtual).extracting(DisponibilidadQueryService.DisponibilidadConTutor::disponibilidad)
                .containsExactly(virtual);
    }

    @Test
    void buscar_conFechaYTutor_consultaSoloEseDia() {
        LocalDate dia = LocalDate.of(2026, 12, 15);
        when(academic.fetchCurso(5L)).thenReturn(Optional.of(new CursoInfo(5L, "MAT1", "Mate", true)));
        when(academic.fetchTutoresActivosDelCurso(5L)).thenReturn(List.of(tutor(3L), tutor(4L)));
        var b = bloque(3L, dia, 10, Modalidad.PRESENCIAL);
        when(repository.findByTutorIdInAndEstadoAndFechaBetweenOrderByFechaAscHoraInicioAsc(
                Set.of(3L), EstadoDisponibilidad.LIBRE, dia, dia)).thenReturn(List.of(b));

        assertThat(service.buscarLibres(5L, dia, Modalidad.PRESENCIAL, 3L))
                .extracting(DisponibilidadQueryService.DisponibilidadConTutor::disponibilidad)
                .containsExactly(b);
    }
}
