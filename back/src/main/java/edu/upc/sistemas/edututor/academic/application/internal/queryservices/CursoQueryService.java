package edu.upc.sistemas.edututor.academic.application.internal.queryservices;

import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Curso;
import edu.upc.sistemas.edututor.academic.infrastructure.persistence.jpa.repositories.CursoRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class CursoQueryService {

    private final CursoRepository cursoRepository;

    public CursoQueryService(CursoRepository cursoRepository) {
        this.cursoRepository = cursoRepository;
    }

    /**
     * @param activo filtra por estado; null devuelve todos
     * @param q      texto a buscar en código o nombre; null o vacío no filtra
     */
    public List<Curso> findAll(Boolean activo, String q) {
        List<Curso> cursos = activo == null
                ? cursoRepository.findAllByOrderByNombreAsc()
                : cursoRepository.findByActivoOrderByNombreAsc(activo);
        if (q == null || q.isBlank()) {
            return cursos;
        }
        String texto = q.trim().toLowerCase(Locale.ROOT);
        return cursos.stream()
                .filter(c -> c.getCodigo().toLowerCase(Locale.ROOT).contains(texto)
                        || c.getNombre().toLowerCase(Locale.ROOT).contains(texto))
                .toList();
    }

    public Curso findById(Long cursoId) {
        return cursoRepository.findById(cursoId)
                .orElseThrow(() -> new ResourceNotFoundException("Curso no encontrado"));
    }

    public Map<Long, Curso> findByIds(Collection<Long> cursoIds) {
        return cursoRepository.findAllById(cursoIds).stream()
                .collect(Collectors.toMap(Curso::getId, Function.identity()));
    }
}
