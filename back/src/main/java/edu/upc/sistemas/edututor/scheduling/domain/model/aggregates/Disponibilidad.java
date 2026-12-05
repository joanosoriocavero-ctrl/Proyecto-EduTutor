package edu.upc.sistemas.edututor.scheduling.domain.model.aggregates;

import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoDisponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.Modalidad;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Bloque horario que un tutor ofrece para tutorías. Usa bloqueo optimista (version) para que
 * dos alumnos no reserven el mismo bloque a la vez.
 */
@Getter
@Entity
@Table(name = "disponibilidad")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Disponibilidad {

    public static final int DURACION_MINIMA_MINUTOS = 30;
    public static final int DURACION_MAXIMA_MINUTOS = 120;
    public static final LocalTime HORA_APERTURA = LocalTime.of(7, 0);
    public static final LocalTime HORA_CIERRE = LocalTime.of(22, 0);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tutor_id", nullable = false, updatable = false)
    private Long tutorId;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Modalidad modalidad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoDisponibilidad estado;

    @Version
    @Column(nullable = false)
    private Long version;

    public Disponibilidad(Long tutorId, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, Modalidad modalidad) {
        if (!horaFin.isAfter(horaInicio)) {
            throw new BusinessRuleException("La hora de fin debe ser posterior a la hora de inicio");
        }
        if (Duration.between(horaInicio, horaFin).toMinutes() < DURACION_MINIMA_MINUTOS) {
            throw new BusinessRuleException("El bloque debe durar al menos " + DURACION_MINIMA_MINUTOS + " minutos");
        }
        if (Duration.between(horaInicio, horaFin).toMinutes() > DURACION_MAXIMA_MINUTOS) {
            throw new BusinessRuleException("El bloque no puede durar más de " + DURACION_MAXIMA_MINUTOS + " minutos");
        }
        if (horaInicio.isBefore(HORA_APERTURA) || horaFin.isAfter(HORA_CIERRE)) {
            throw new BusinessRuleException("El bloque debe estar entre las " + HORA_APERTURA + " y las " + HORA_CIERRE);
        }
        this.tutorId = tutorId;
        this.fecha = fecha;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
        this.modalidad = modalidad;
        this.estado = EstadoDisponibilidad.LIBRE;
    }

    public LocalDateTime inicio() {
        return fecha.atTime(horaInicio);
    }

    public long duracionMinutos() {
        return Duration.between(horaInicio, horaFin).toMinutes();
    }

    public boolean esLibre() {
        return estado == EstadoDisponibilidad.LIBRE;
    }

    public boolean yaInicio(LocalDateTime ahora) {
        return !inicio().isAfter(ahora);
    }

    /** Dos bloques del mismo día se traslapan si uno empieza antes de que termine el otro. */
    public boolean seTraslapaCon(LocalDate otraFecha, LocalTime otroInicio, LocalTime otroFin) {
        return fecha.equals(otraFecha) && horaInicio.isBefore(otroFin) && horaFin.isAfter(otroInicio);
    }

    public void reservar() {
        if (!esLibre()) {
            throw new ConflictException("El horario ya no está disponible");
        }
        this.estado = EstadoDisponibilidad.RESERVADO;
    }

    public void liberar() {
        this.estado = EstadoDisponibilidad.LIBRE;
    }

    public void bloquear() {
        if (estado == EstadoDisponibilidad.RESERVADO) {
            throw new BusinessRuleException("No se puede eliminar un horario que ya tiene una reserva");
        }
        this.estado = EstadoDisponibilidad.BLOQUEADO;
    }
}
