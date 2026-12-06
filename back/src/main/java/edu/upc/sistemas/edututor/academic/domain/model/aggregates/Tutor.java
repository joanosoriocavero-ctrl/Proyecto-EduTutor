package edu.upc.sistemas.edututor.academic.domain.model.aggregates;

import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Perfil de un usuario con rol TUTOR. Referencia a los cursos que dicta solo por id (tabla tutor_curso).
 */
@Getter
@Entity
@Table(name = "tutor")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Tutor {

    public static final int MAX_HORAS_DEFAULT = 10;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false, unique = true, updatable = false)
    private Long usuarioId;

    @Column(nullable = false, length = 100)
    private String especialidad;

    @Column(name = "max_horas_semana", nullable = false)
    private Short maxHorasSemana;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tutor_curso", joinColumns = @JoinColumn(name = "tutor_id"))
    @Column(name = "curso_id", nullable = false)
    private Set<Long> cursoIds = new HashSet<>();

    public Tutor(Long usuarioId, String especialidad, Integer maxHorasSemana) {
        this.usuarioId = usuarioId;
        actualizar(especialidad, maxHorasSemana);
    }

    public void actualizar(String especialidad, Integer maxHorasSemana) {
        int horas = maxHorasSemana == null ? MAX_HORAS_DEFAULT : maxHorasSemana;
        if (horas < 1 || horas > 40) {
            throw new BusinessRuleException("Las horas máximas por semana deben estar entre 1 y 40");
        }
        this.especialidad = especialidad.trim();
        this.maxHorasSemana = (short) horas;
    }

    public void asignarCursos(Collection<Long> nuevosCursoIds) {
        cursoIds.clear();
        cursoIds.addAll(nuevosCursoIds);
    }

    /** HU03 - Asigna un curso; 409 si el tutor ya lo tiene. */
    public void asignarCurso(Long cursoId) {
        if (!cursoIds.add(cursoId)) {
            throw new ConflictException("El curso ya está asignado a este tutor");
        }
    }

    /** HU03 - Retira un curso; 404 si el tutor no lo tenía. */
    public void retirarCurso(Long cursoId) {
        if (!cursoIds.remove(cursoId)) {
            throw new ResourceNotFoundException("El tutor no tiene asignado ese curso");
        }
    }

    public boolean dictaCurso(Long cursoId) {
        return cursoIds.contains(cursoId);
    }

    public Set<Long> getCursoIds() {
        return Collections.unmodifiableSet(cursoIds);
    }
}
