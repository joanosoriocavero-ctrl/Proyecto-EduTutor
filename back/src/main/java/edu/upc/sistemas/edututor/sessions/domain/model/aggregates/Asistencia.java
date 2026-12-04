package edu.upc.sistemas.edututor.sessions.domain.model.aggregates;

import edu.upc.sistemas.edututor.sessions.domain.model.valueobjects.EstadoAsistencia;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Asistencia del alumno a una sesión de tutoría. Solo hay una por sesión.
 */
@Getter
@Entity
@Table(name = "asistencia")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Asistencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sesion_id", nullable = false, unique = true, updatable = false)
    private Long sesionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoAsistencia estado;

    @Column(name = "registrado_en", nullable = false, updatable = false)
    private LocalDateTime registradoEn;

    public Asistencia(Long sesionId, EstadoAsistencia estado, LocalDateTime registradoEn) {
        this.sesionId = sesionId;
        this.estado = estado;
        this.registradoEn = registradoEn;
    }
}
