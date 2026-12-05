package edu.upc.sistemas.edututor.scheduling.application.internal.eventhandlers;

import edu.upc.sistemas.edututor.iam.domain.model.events.UsuarioDesactivadoEvent;
import edu.upc.sistemas.edututor.scheduling.application.internal.commandservices.ReservaCommandService;
import edu.upc.sistemas.edututor.scheduling.application.internal.outboundservices.acl.ExternalAcademicService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioDesactivadoEventHandlerTest {

    @Mock ExternalAcademicService externalAcademicService;
    @Mock ReservaCommandService reservaCommandService;
    @InjectMocks UsuarioDesactivadoEventHandler handler;

    @Test
    void alumnoDesactivado_cancelaSusReservas() {
        when(externalAcademicService.buscarAlumnoIdDelUsuario(50L)).thenReturn(Optional.of(5L));

        handler.on(new UsuarioDesactivadoEvent(50L, "ALUMNO"));

        verify(reservaCommandService).cancelarReservasFuturasDelAlumno(5L);
    }

    @Test
    void tutorDesactivado_cancelaSuAgenda() {
        when(externalAcademicService.buscarTutorIdDelUsuario(10L)).thenReturn(Optional.of(1L));

        handler.on(new UsuarioDesactivadoEvent(10L, "TUTOR"));

        verify(reservaCommandService).cancelarAgendaFuturaDelTutor(1L);
    }

    @Test
    void coordinadorDesactivado_noHaceNada() {
        handler.on(new UsuarioDesactivadoEvent(1L, "COORDINADOR"));

        verifyNoInteractions(reservaCommandService, externalAcademicService);
    }
}
