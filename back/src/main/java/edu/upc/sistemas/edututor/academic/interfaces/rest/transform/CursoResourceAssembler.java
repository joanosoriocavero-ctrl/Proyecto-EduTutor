package edu.upc.sistemas.edututor.academic.interfaces.rest.transform;

import edu.upc.sistemas.edututor.academic.domain.model.aggregates.Curso;
import edu.upc.sistemas.edututor.academic.interfaces.rest.resources.CursoResource;
import edu.upc.sistemas.edututor.academic.interfaces.rest.resources.CursoResumenResource;

public final class CursoResourceAssembler {

    private CursoResourceAssembler() {
    }

    public static CursoResource toResource(Curso c) {
        return new CursoResource(c.getId(), c.getCodigo(), c.getNombre(), c.getDescripcion(), c.isActivo(),
                c.getCreatedAt(), c.getUpdatedAt());
    }

    public static CursoResumenResource toResumen(Curso c) {
        return new CursoResumenResource(c.getId(), c.getCodigo(), c.getNombre());
    }
}
