package edu.upc.sistemas.edututor.sessions.domain.model.events;

/**
 * Evento de dominio: el tutor marcó NO_ASISTIO en una sesión. Tracking lo escucha para generar
 * la alerta automática de riesgo (HU13).
 */
public record InasistenciaRegistradaEvent(Long sesionId, Long alumnoId) {
}
