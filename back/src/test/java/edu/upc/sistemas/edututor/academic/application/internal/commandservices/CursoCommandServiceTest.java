package edu.upc.sistemas.edututor.academic.application.internal.commandservices;

import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Curso;
import edu.upc.sistemas.edututor.academic.domain.model.commands.CreateCursoCommand;
import edu.upc.sistemas.edututor.academic.domain.model.commands.UpdateCursoCommand;
import edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories.CursoRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CursoCommandServiceTest {

    @Mock CursoRepository cursoRepository;
    @InjectMocks CursoCommandService service;

    @Test
    void crear_normalizaCodigoEnMayusculas() {
        when(cursoRepository.existsByCodigoIgnoreCase("mat101")).thenReturn(false);
        when(cursoRepository.save(any(Curso.class))).thenAnswer(inv -> inv.getArgument(0));

        Curso c = service.handle(new CreateCursoCommand("mat101", " Matemática I ", " "));

        assertThat(c.getCodigo()).isEqualTo("MAT101");
        assertThat(c.getNombre()).isEqualTo("Matemática I");
        assertThat(c.getDescripcion()).isNull();
        assertThat(c.isActivo()).isTrue();
    }

    @Test
    void crear_codigoDuplicado_lanzaConflict() {
        when(cursoRepository.existsByCodigoIgnoreCase("MAT101")).thenReturn(true);

        assertThatThrownBy(() -> service.handle(new CreateCursoCommand("MAT101", "Matemática", null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void editar_cursoInexistente_lanzaNotFound() {
        when(cursoRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.handle(new UpdateCursoCommand(9L, "X1", "X", null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void desactivar_cambiaEstado() {
        Curso c = new Curso("FIS1", "Física", null);
        when(cursoRepository.findById(1L)).thenReturn(Optional.of(c));

        service.cambiarEstado(1L, false);

        assertThat(c.isActivo()).isFalse();
    }
}
