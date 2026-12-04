package edu.upc.sistemas.edututor.academic.interfaces.rest.transform;

import edu.upc.sistemas.edututor.academic.application.internal.queryservices.TutorQueryService.TutorConUsuario;
import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Curso;
import edu.upc.sistemas.edututor.academic.interfaces.rest.resources.CursoResumenResource;
import edu.upc.sistemas.edututor.academic.interfaces.rest.resources.TutorResource;

import java.util.Comparator;
import java.util.Map;

public final class TutorResourceAssembler {

    private TutorResourceAssembler() {
    }

    /**
     * @param cursos cursos indexados por id; debe contener los cursos del tutor
     */
    public static TutorResource toResource(TutorConUsuario t, Map<Long, Curso> cursos) {
        var cursosTutor = t.tutor().getCursoIds().stream()
                .map(cursos::get)
                .filter(c -> c != null)
                .map(CursoResourceAssembler::toResumen)
                .sorted(Comparator.comparing(CursoResumenResource::nombre))
                .toList();
        return new TutorResource(t.tutor().getId(), t.tutor().getUsuarioId(), t.usuario().nombreCompleto(),
                t.usuario().email(), t.tutor().getEspecialidad(), t.tutor().getMaxHorasSemana(),
                t.usuario().activo(), cursosTutor);
    }
}
