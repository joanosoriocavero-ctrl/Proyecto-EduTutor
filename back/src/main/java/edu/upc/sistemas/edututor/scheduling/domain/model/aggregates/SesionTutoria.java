package edu.upc.sistemas.edututor.scheduling.domain.model.aggregates;

import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoSesion;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.model.AuditableEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Reserva de un alumno sobre un bloque de disponibilidad. El contexto sessions la cierra
 * como REALIZADA o NO_ASISTIO al registrar la asistencia.
 */
@Getter
@Entity
@Table(name = "sesion_tutoria")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SesionTutoria extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "disponibilidad_id", nullable = false)
    private Long disponibilidadId;

    @Column(name = "alumno_id", nullable = false, updatable = false)
    private Long alumnoId;

    @Column(name = "curso_id", nullable = false, updatable = false)
    private Long cursoId;

    @Column(nullable = false, length = 200)
    private String tema;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoSesion estado;

    @Version
    @Column(nullable = false)
    private Long version;

    public SesionTutoria(Long disponibilidadId, Long alumnoId, Long cursoId, String tema) {
        this.disponibilidadId = disponibilidadId;
        this.alumnoId = alumnoId;
        this.cursoId = cursoId;
        this.tema = tema.trim();
        this.estado = EstadoSesion.RESERVADA;
    }

    public boolean estaReservada() {
        return estado == EstadoSesion.RESERVADA;
    }

    public void marcarRealizada() {
        cerrar(EstadoSesion.REALIZADA);
    }

    public void marcarNoAsistio() {
        cerrar(EstadoSesion.NO_ASISTIO);
    }

    /** HU08: con 24 h o más de anticipación queda CANCELADA; con menos, CANCELADA_TARDIA. */
    public void cancelar(boolean tardia) {
        cerrar(tardia ? EstadoSesion.CANCELADA_TARDIA : EstadoSesion.CANCELADA);
    }

    /** HU08: mueve la reserva a otro bloque del mismo tutor. */
    public void reprogramar(Long nuevaDisponibilidadId) {
        if (!estaReservada()) {
            throw new BusinessRuleException("Solo se reprograman sesiones reservadas (estado actual: " + estado + ")");
        }
        if (nuevaDisponibilidadId.equals(disponibilidadId)) {
            throw new BusinessRuleException("Debe elegir un horario distinto al actual");
        }
        this.disponibilidadId = nuevaDisponibilidadId;
    }

    private void cerrar(EstadoSesion nuevoEstado) {
        if (!estaReservada()) {
            throw new BusinessRuleException("La sesión ya no está en estado RESERVADA (estado actual: " + estado + ")");
        }
        this.estado = nuevoEstado;
    }
}
