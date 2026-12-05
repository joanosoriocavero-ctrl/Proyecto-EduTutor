package edu.upc.sistemas.edututor.tracking.application.internal.eventhandlers;

import edu.upc.sistemas.edututor.sessions.domain.model.events.InasistenciaRegistradaEvent;
import edu.upc.sistemas.edututor.tracking.application.internal.commandservices.AlertaRiesgoCommandService;
import edu.upc.sistemas.edututor.tracking.application.internal.outboundservices.acl.ExternalSchedulingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InasistenciaRegistradaEventHandlerTest {

    @Mock ExternalSchedulingService externalSchedulingService;
    @Mock AlertaRiesgoCommandService alertaCommandService;
    @InjectMocks InasistenciaRegistradaEventHandler handler;

    @Test
    void cuentaInasistenciasYEvaluaAlerta() {
        when(externalSchedulingService.contarInasistencias(5L)).thenReturn(3L);
        when(alertaCommandService.evaluarInasistencias(5L, 3L)).thenReturn(Optional.empty());

        handler.on(new InasistenciaRegistradaEvent(30L, 5L));

        verify(alertaCommandService).evaluarInasistencias(5L, 3L);
    }
}
