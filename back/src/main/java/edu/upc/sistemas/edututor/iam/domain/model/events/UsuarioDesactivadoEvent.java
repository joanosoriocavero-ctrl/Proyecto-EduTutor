package edu.upc.sistemas.edututor.iam.domain.model.events;

/**
 * Evento de dominio: el coordinador desactivó un usuario. Scheduling lo escucha para cancelar sus
 * reservas futuras (HU02 CA3).
 */
public record UsuarioDesactivadoEvent(Long usuarioId, String rol) {
}
