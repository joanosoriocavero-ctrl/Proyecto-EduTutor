package edu.upc.sistemas.edututor.academic.application.internal.commandservices;

import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Alumno;
import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Tutor;
import edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories.AlumnoRepository;
import edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories.TutorRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PerfilAcademicoCommandServiceTest {

    @Mock AlumnoRepository alumnoRepository;
    @Mock TutorRepository tutorRepository;
    @InjectMocks PerfilAcademicoCommandService service;

    private static Alumno alumno() {
        Alumno a = new Alumno(30L, "A2026001", "Computación", 3);
        ReflectionTestUtils.setField(a, "id", 4L);
        return a;
    }

    @Test
    void crearAlumno_normalizaCodigoYGuarda() {
        when(alumnoRepository.existsByCodigoIgnoreCase("a2026001")).thenReturn(false);
        when(alumnoRepository.save(any(Alumno.class))).thenAnswer(inv -> inv.getArgument(0));

        Alumno a = service.crearAlumno(30L, " a2026001 ", " Computación ", 3);

        assertThat(a.getCodigo()).isEqualTo("A2026001");
        assertThat(a.getCarrera()).isEqualTo("Computación");
        assertThat(a.getUsuarioId()).isEqualTo(30L);
    }

    @Test
    void crearAlumno_codigoDuplicado_lanzaConflict() {
        when(alumnoRepository.existsByCodigoIgnoreCase("A2026001")).thenReturn(true);

        assertThatThrownBy(() -> service.crearAlumno(30L, "A2026001", "Computación", 3))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Ya existe un alumno con el código A2026001");
        verify(alumnoRepository, never()).save(any());
    }

    @Test
    void crearAlumno_cicloFueraDeRango_lanzaBusinessRule() {
        assertThatThrownBy(() -> service.crearAlumno(30L, "A1", "Computación", 11))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.crearAlumno(30L, "A1", "Computación", 0))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void actualizarAlumno_cambiaSusDatos() {
        Alumno a = alumno();
        when(alumnoRepository.findByUsuarioId(30L)).thenReturn(Optional.of(a));
        when(alumnoRepository.existsByCodigoIgnoreCaseAndIdNot("A2026009", 4L)).thenReturn(false);

        service.actualizarAlumno(30L, "A2026009", "Industrial", 5);

        assertThat(a.getCodigo()).isEqualTo("A2026009");
        assertThat(a.getCarrera()).isEqualTo("Industrial");
        assertThat(a.getCiclo()).isEqualTo((short) 5);
    }

    @Test
    void actualizarAlumno_codigoDeOtroAlumno_lanzaConflict() {
        when(alumnoRepository.findByUsuarioId(30L)).thenReturn(Optional.of(alumno()));
        when(alumnoRepository.existsByCodigoIgnoreCaseAndIdNot("a2026009", 4L)).thenReturn(true);

        assertThatThrownBy(() -> service.actualizarAlumno(30L, "a2026009", "Industrial", 5))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Ya existe un alumno con el código A2026009");
    }

    @Test
    void actualizarAlumno_sinPerfil_lanzaNotFound() {
        when(alumnoRepository.findByUsuarioId(30L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.actualizarAlumno(30L, "A1", "C", 1))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void crearTutor_sinHoras_usaElValorPorDefecto() {
        when(tutorRepository.save(any(Tutor.class))).thenAnswer(inv -> inv.getArgument(0));

        Tutor t = service.crearTutor(20L, " Matemática ", null);

        assertThat(t.getMaxHorasSemana()).isEqualTo((short) Tutor.MAX_HORAS_DEFAULT);
        assertThat(t.getEspecialidad()).isEqualTo("Matemática");
    }

    @Test
    void crearTutor_horasFueraDeRango_lanzaBusinessRule() {
        assertThatThrownBy(() -> service.crearTutor(20L, "Matemática", 41)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.crearTutor(20L, "Matemática", 0)).isInstanceOf(BusinessRuleException.class);
        verify(tutorRepository, never()).save(any());
    }

    @Test
    void actualizarTutor_cambiaEspecialidadYHoras() {
        Tutor t = new Tutor(20L, "Matemática", 10);
        when(tutorRepository.findByUsuarioId(20L)).thenReturn(Optional.of(t));

        service.actualizarTutor(20L, "Física", 15);

        assertThat(t.getEspecialidad()).isEqualTo("Física");
        assertThat(t.getMaxHorasSemana()).isEqualTo((short) 15);
    }

    @Test
    void actualizarTutor_sinPerfil_lanzaNotFound() {
        when(tutorRepository.findByUsuarioId(20L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.actualizarTutor(20L, "Física", 15))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
