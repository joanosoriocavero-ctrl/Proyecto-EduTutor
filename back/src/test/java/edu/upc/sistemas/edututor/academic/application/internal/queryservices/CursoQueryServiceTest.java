package edu.upc.sistemas.edututor.academic.application.internal.queryservices;

import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Curso;
import edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories.CursoRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CursoQueryServiceTest {

    @Mock CursoRepository cursoRepository;
    @InjectMocks CursoQueryService service;

    private static Curso curso(long id, String codigo, String nombre) {
        Curso c = new Curso(codigo, nombre, null);
        ReflectionTestUtils.setField(c, "id", id);
        return c;
    }

    final Curso mat = curso(1L, "MAT101", "Matemática Básica");
    final Curso fis = curso(2L, "FIS101", "Física I");

    @Test
    void sinFiltros_devuelveTodosOrdenadosPorNombre() {
        when(cursoRepository.findAllByOrderByNombreAsc()).thenReturn(List.of(fis, mat));

        assertThat(service.findAll(null, null)).containsExactly(fis, mat);
        verify(cursoRepository, never()).findByActivoOrderByNombreAsc(anyBoolean());
    }

    @Test
    void conEstado_usaElFiltroDelRepositorio() {
        when(cursoRepository.findByActivoOrderByNombreAsc(false)).thenReturn(List.of(fis));

        assertThat(service.findAll(false, "  ")).containsExactly(fis);
    }

    @Test
    void texto_buscaEnCodigoSinDistinguirMayusculas() {
        when(cursoRepository.findAllByOrderByNombreAsc()).thenReturn(List.of(fis, mat));

        assertThat(service.findAll(null, " mat1 ")).containsExactly(mat);
    }

    @Test
    void texto_buscaEnNombre() {
        when(cursoRepository.findByActivoOrderByNombreAsc(true)).thenReturn(List.of(fis, mat));

        assertThat(service.findAll(true, "FÍSICA")).containsExactly(fis);
        assertThat(service.findAll(true, "química")).isEmpty();
    }

    @Test
    void findById_inexistente_lanzaNotFound() {
        when(cursoRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(9L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Curso no encontrado");
    }

    @Test
    void findById_existente_loDevuelve() {
        when(cursoRepository.findById(1L)).thenReturn(Optional.of(mat));

        assertThat(service.findById(1L)).isSameAs(mat);
    }

    @Test
    void findByIds_indexaPorId() {
        when(cursoRepository.findAllById(List.of(1L, 2L))).thenReturn(List.of(mat, fis));

        assertThat(service.findByIds(List.of(1L, 2L))).containsEntry(1L, mat).containsEntry(2L, fis);
    }
}
