package edu.upc.sistemas.edututor.sessions.domain.model.aggregates;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Observación y recomendación del tutor sobre una sesión realizada (HU11).
 */
@Getter
@Entity
@Table(name = "observacion")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Observacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sesion_id", nullable = false, updatable = false)
    private Long sesionId;

    @Column(nullable = false, length = 1000)
    private String contenido;

    @Column(length = 1000)
    private String recomendacion;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Observacion(Long sesionId, String contenido, String recomendacion, LocalDateTime createdAt) {
        this.sesionId = sesionId;
        this.contenido = contenido.trim();
        this.recomendacion = recomendacion == null || recomendacion.isBlank() ? null : recomendacion.trim();
        this.createdAt = createdAt;
    }
}
