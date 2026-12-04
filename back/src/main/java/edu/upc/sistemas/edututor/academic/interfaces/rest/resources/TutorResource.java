package edu.upc.sistemas.edututor.academic.interfaces.rest.resources;

import java.util.List;

public record TutorResource(Long id, Long usuarioId, String nombreCompleto, String email, String especialidad,
                            int maxHorasSemana, boolean activo, List<CursoResumenResource> cursos) {
}
