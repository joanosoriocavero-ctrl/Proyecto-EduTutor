package edu.upc.sistemas.edututor.academic.interfaces.acl;

import java.util.Set;

public record TutorInfo(Long id, Long usuarioId, String nombreCompleto, String email, String especialidad,
                        int maxHorasSemana, boolean activo, Set<Long> cursoIds) {

    public boolean dictaCurso(Long cursoId) {
        return cursoIds.contains(cursoId);
    }
}
