package edu.upc.sistemas.edututor.tracking.domain.model.aggregates;

import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Calificación de 1 a 5 que el alumno da a una sesión realizada (HU16). Una por sesión.
 */
@Getter
@Entity
@Table(name = "evaluacion_sesion")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EvaluacionSesion {

    public static final int PUNTUACION_MINIMA = 1;
    public static final int PUNTUACION_MAXIMA = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sesion_id", nullable = false, unique = true, updatable = false)
    private Long sesionId;

    @Column(nullable = false, updatable = false)
    private Short puntuacion;

    @Column(length = 500, updatable = false)
    private String comentario;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public EvaluacionSesion(Long sesionId, int puntuacion, String comentario, LocalDateTime createdAt) {
        if (puntuacion < PUNTUACION_MINIMA || puntuacion > PUNTUACION_MAXIMA) {
            throw new BusinessRuleException("La puntuación debe estar entre " + PUNTUACION_MINIMA + " y "
                    + PUNTUACION_MAXIMA);
        }
        this.sesionId = sesionId;
        this.puntuacion = (short) puntuacion;
        this.comentario = comentario == null || comentario.isBlank() ? null : comentario.trim();
        this.createdAt = createdAt;
    }
}
