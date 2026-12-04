package edu.upc.sistemas.edututor.academic.application.internal.commandservices;

import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Curso;
import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Tutor;
import edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories.CursoRepository;
import edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories.TutorRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TutorCommandServiceTest {

    @Mock TutorRepository tutorRepository;
    @Mock CursoRepository cursoRepository;
    @InjectMocks TutorCommandService service;

    private Curso curso(long id, boolean activo) {
        Curso c = new Curso("C" + id, "Curso " + id, null);
        ReflectionTestUtils.setField(c, "id", id);
        if (!activo) c.desactivar();
        return c;
    }

    @Test
    void asignarCursos_reemplazaLaAsignacion() {
        Tutor t = new Tutor(5L, "Matemática", null);
        t.asignarCursos(Set.of(99L));
        when(tutorRepository.findById(1L)).thenReturn(Optional.of(t));
        when(cursoRepository.findAllById(Set.of(1L, 2L))).thenReturn(List.of(curso(1, true), curso(2, true)));

        service.asignarCursos(1L, Set.of(1L, 2L));

        assertThat(t.getCursoIds()).containsExactlyInAnyOrder(1L, 2L);
    }

    @Test
    void asignarCursoInactivo_lanzaBusinessRule() {
        when(tutorRepository.findById(1L)).thenReturn(Optional.of(new Tutor(5L, "Mat", null)));
        when(cursoRepository.findAllById(Set.of(1L))).thenReturn(List.of(curso(1, false)));

        assertThatThrownBy(() -> service.asignarCursos(1L, Set.of(1L))).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void asignarCursoInexistente_lanzaNotFound() {
        when(tutorRepository.findById(1L)).thenReturn(Optional.of(new Tutor(5L, "Mat", null)));
        when(cursoRepository.findAllById(Set.of(1L, 2L))).thenReturn(List.of(curso(1, true)));

        assertThatThrownBy(() -> service.asignarCursos(1L, Set.of(1L, 2L)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
