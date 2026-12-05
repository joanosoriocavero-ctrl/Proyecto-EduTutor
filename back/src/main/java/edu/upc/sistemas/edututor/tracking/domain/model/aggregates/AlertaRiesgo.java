package edu.upc.sistemas.edututor.tracking.domain.model.aggregates;

import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.EstadoAlerta;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.OrigenAlerta;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Alerta de riesgo académico de un alumno (HU13). Mientras esté ABIERTA o EN_SEGUIMIENTO el alumno
 * figura en riesgo; al cerrar todas sus alertas deja de estarlo (HU14).
 */
@Getter
@Entity
@Table(name = "alerta_riesgo")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AlertaRiesgo {

    public static final String MOTIVO_INASISTENCIA = "INASISTENCIA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "alumno_id", nullable = false, updatable = false)
    private Long alumnoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private OrigenAlerta origen;

    @Column(nullable = false, length = 50, updatable = false)
    private String motivo;

    @Column(length = 1000)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoAlerta estado;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    private AlertaRiesgo(Long alumnoId, OrigenAlerta origen, String motivo, String descripcion, LocalDateTime ahora) {
        this.alumnoId = alumnoId;
        this.origen = origen;
        this.motivo = normalizarMotivo(motivo);
        this.descripcion = descripcion == null || descripcion.isBlank() ? null : descripcion.trim();
        this.estado = EstadoAlerta.ABIERTA;
        this.createdAt = ahora;
        this.updatedAt = ahora;
    }

    public static AlertaRiesgo manual(Long alumnoId, String motivo, String descripcion, LocalDateTime ahora) {
        return new AlertaRiesgo(alumnoId, OrigenAlerta.MANUAL, motivo, descripcion, ahora);
    }

    public static AlertaRiesgo porInasistencias(Long alumnoId, long inasistencias, LocalDateTime ahora) {
        return new AlertaRiesgo(alumnoId, OrigenAlerta.AUTOMATICA, MOTIVO_INASISTENCIA,
                "Alerta automática por acumular " + inasistencias + " inasistencias.", ahora);
    }

    public static String normalizarMotivo(String motivo) {
        return motivo.trim().toUpperCase().replace(' ', '_');
    }

    /** ABIERTA -> EN_SEGUIMIENTO -> CERRADA (también ABIERTA -> CERRADA). Una alerta cerrada no se reabre. */
    public void cambiarEstado(EstadoAlerta nuevoEstado, LocalDateTime ahora) {
        if (estado == EstadoAlerta.CERRADA) {
            throw new BusinessRuleException("La alerta ya está cerrada");
        }
        if (nuevoEstado == EstadoAlerta.ABIERTA) {
            throw new BusinessRuleException("Una alerta no puede volver al estado ABIERTA");
        }
        if (nuevoEstado == estado) {
            throw new BusinessRuleException("La alerta ya está en estado " + estado);
        }
        this.estado = nuevoEstado;
        this.updatedAt = ahora;
    }
}
