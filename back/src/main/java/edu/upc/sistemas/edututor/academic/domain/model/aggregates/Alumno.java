package edu.upc.sistemas.edututor.academic.domain.model.aggregates;

import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Perfil académico de un usuario con rol ALUMNO.
 */
@Getter
@Entity
@Table(name = "alumno")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Alumno {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false, unique = true, updatable = false)
    private Long usuarioId;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String carrera;

    @Column(nullable = false)
    private Short ciclo;

    public Alumno(Long usuarioId, String codigo, String carrera, int ciclo) {
        this.usuarioId = usuarioId;
        actualizar(codigo, carrera, ciclo);
    }

    public void actualizar(String codigo, String carrera, int ciclo) {
        if (ciclo < 1 || ciclo > 10) {
            throw new BusinessRuleException("El ciclo debe estar entre 1 y 10");
        }
        this.codigo = codigo.trim().toUpperCase();
        this.carrera = carrera.trim();
        this.ciclo = (short) ciclo;
    }
}
