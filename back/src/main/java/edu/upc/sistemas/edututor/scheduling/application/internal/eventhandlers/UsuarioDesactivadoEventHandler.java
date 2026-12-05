package edu.upc.sistemas.edututor.scheduling.application.internal.eventhandlers;

import edu.upc.sistemas.edututor.iam.domain.model.events.UsuarioDesactivadoEvent;
import edu.upc.sistemas.edututor.scheduling.application.internal.commandservices.ReservaCommandService;
import edu.upc.sistemas.edututor.scheduling.application.internal.outboundservices.acl.ExternalAcademicService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * HU02 CA3: al desactivar un alumno se cancelan sus reservas futuras; al desactivar un tutor, las sesiones
 * de sus bloques futuros. Corre en la misma transacción que la desactivación.
 */
@Component
public class UsuarioDesactivadoEventHandler {

    private static final Logger log = LoggerFactory.getLogger(UsuarioDesactivadoEventHandler.class);

    private final ExternalAcademicService externalAcademicService;
    private final ReservaCommandService reservaCommandService;

    public UsuarioDesactivadoEventHandler(ExternalAcademicService externalAcademicService,
                                          ReservaCommandService reservaCommandService) {
        this.externalAcademicService = externalAcademicService;
        this.reservaCommandService = reservaCommandService;
    }

    @EventListener
    public void on(UsuarioDesactivadoEvent event) {
        switch (event.rol()) {
            case "ALUMNO" -> externalAcademicService.buscarAlumnoIdDelUsuario(event.usuarioId())
                    .map(reservaCommandService::cancelarReservasFuturasDelAlumno)
                    .ifPresent(n -> log.info("Usuario {} desactivado: {} reservas canceladas", event.usuarioId(), n));
            case "TUTOR" -> externalAcademicService.buscarTutorIdDelUsuario(event.usuarioId())
                    .map(reservaCommandService::cancelarAgendaFuturaDelTutor)
                    .ifPresent(n -> log.info("Tutor {} desactivado: {} sesiones canceladas", event.usuarioId(), n));
            default -> { }
        }
    }
}
