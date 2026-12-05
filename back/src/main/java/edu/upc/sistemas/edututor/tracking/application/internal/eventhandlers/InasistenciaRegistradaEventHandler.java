package edu.upc.sistemas.edututor.tracking.application.internal.eventhandlers;

import edu.upc.sistemas.edututor.sessions.domain.model.events.InasistenciaRegistradaEvent;
import edu.upc.sistemas.edututor.tracking.application.internal.commandservices.AlertaRiesgoCommandService;
import edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl.ExternalSchedulingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * HU13 CA2: al registrarse un NO_ASISTIO se cuentan las inasistencias del alumno y, si llega al umbral,
 * se genera la alerta automática. Corre en la misma transacción que el registro de asistencia.
 */
@Component
public class InasistenciaRegistradaEventHandler {

    private static final Logger log = LoggerFactory.getLogger(InasistenciaRegistradaEventHandler.class);

    private final ExternalSchedulingService externalSchedulingService;
    private final AlertaRiesgoCommandService alertaCommandService;

    public InasistenciaRegistradaEventHandler(ExternalSchedulingService externalSchedulingService,
                                              AlertaRiesgoCommandService alertaCommandService) {
        this.externalSchedulingService = externalSchedulingService;
        this.alertaCommandService = alertaCommandService;
    }

    @EventListener
    public void on(InasistenciaRegistradaEvent event) {
        long inasistencias = externalSchedulingService.contarInasistencias(event.alumnoId());
        alertaCommandService.evaluarInasistencias(event.alumnoId(), inasistencias)
                .ifPresent(a -> log.info("Alerta automática {} creada para el alumno {} ({} inasistencias)",
                        a.getId(), event.alumnoId(), inasistencias));
    }
}
