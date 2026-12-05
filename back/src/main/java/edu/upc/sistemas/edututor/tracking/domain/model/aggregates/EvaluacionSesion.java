package edu.upc.sistemas.edututor.tracking.domain.model.aggregates;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "evaluacion_sesion",
        uniqueConstraints = @UniqueConstraint(name = "uk_evaluacion_sesion", columnNames = "sesion_id")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvaluacionSesion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sesion_id", nullable = false, unique = true)
    private Long sesionId;

    @Column(name = "puntuacion", nullable = false)
    private Short puntuacion;

    @Column(name = "comentario", length = 500)
    private String comentario;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}