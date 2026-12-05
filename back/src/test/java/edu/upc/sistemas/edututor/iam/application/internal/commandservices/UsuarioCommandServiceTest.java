package edu.upc.sistemas.edututor.iam.application.internal.commandservices;

import edu.upc.sistemas.edututor.iam.application.internal.outboundservices.HashingService;
import edu.upc.sistemas.edututor.iam.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.iam.domain.model.aggregates.Usuario;
import edu.upc.sistemas.edututor.iam.domain.model.commands.CreateUsuarioCommand;
import edu.upc.sistemas.edututor.iam.domain.model.commands.DatosAlumno;
import edu.upc.sistemas.edututor.iam.domain.model.commands.DatosTutor;
import edu.upc.sistemas.edututor.iam.domain.model.valueobjects.Rol;
import edu.upc.sistemas.edututor.iam.infrastructure.persistence.jpa.repositories.UsuarioRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioCommandServiceTest {

    @Mock UsuarioRepository usuarioRepository;
    @Mock HashingService hashingService;
    @Mock ExternalAcademicService externalAcademicService;
    @Mock org.springframework.context.ApplicationEventPublisher eventPublisher;
    @InjectMocks UsuarioCommandService service;

    private CreateUsuarioCommand alumnoCommand(String email) {
        return new CreateUsuarioCommand("Ana", "Pérez", email, "Clave2026", Rol.ALUMNO,
                new DatosAlumno("A2026001", "Computación", 3), null);
    }

    @Test
    void crearAlumno_guardaUsuarioConPasswordCifradaYCreaPerfil() {
        when(usuarioRepository.existsByEmailIgnoreCase("Ana@Horizonte.edu.pe")).thenReturn(false);
        when(hashingService.encode("Clave2026")).thenReturn("hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 7L);
            return u;
        });

        Usuario u = service.handle(alumnoCommand("Ana@Horizonte.edu.pe "));

        assertThat(u.getEmail()).isEqualTo("ana@horizonte.edu.pe");
        assertThat(u.getPasswordHash()).isEqualTo("hash");
        verify(externalAcademicService).crearAlumno(eq(7L), any(DatosAlumno.class));
    }

    @Test
    void crear_emailDuplicado_lanzaConflict() {
        when(usuarioRepository.existsByEmailIgnoreCase("ana@horizonte.edu.pe")).thenReturn(true);

        assertThatThrownBy(() -> service.handle(alumnoCommand("ana@horizonte.edu.pe")))
                .isInstanceOf(ConflictException.class);
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void crearTutor_sinDatosDeTutor_lanzaBusinessRule() {
        var cmd = new CreateUsuarioCommand("Luis", "Ramos", "luis@horizonte.edu.pe", "Clave2026", Rol.TUTOR,
                null, null);

        assertThatThrownBy(() -> service.handle(cmd)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void crearTutor_creaPerfilDeTutor() {
        var cmd = new CreateUsuarioCommand("Luis", "Ramos", "luis@horizonte.edu.pe", "Clave2026", Rol.TUTOR,
                null, new DatosTutor("Matemática", 12));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        service.handle(cmd);

        verify(externalAcademicService).crearTutor(any(), eq(new DatosTutor("Matemática", 12)));
        verify(externalAcademicService, never()).crearAlumno(any(), any());
    }

    @Test
    void desactivarPropiaCuenta_lanzaBusinessRule() {
        Usuario coord = new Usuario("C", "D", "c@horizonte.edu.pe", "h", Rol.COORDINADOR);
        ReflectionTestUtils.setField(coord, "id", 1L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(coord));

        assertThatThrownBy(() -> service.cambiarEstado(1L, false, 1L)).isInstanceOf(BusinessRuleException.class);
        assertThat(coord.isActivo()).isTrue();
    }

    @Test
    void desactivarOtroUsuario_loDesactiva() {
        Usuario alumno = new Usuario("A", "B", "a@horizonte.edu.pe", "h", Rol.ALUMNO);
        ReflectionTestUtils.setField(alumno, "id", 2L);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(alumno));

        service.cambiarEstado(2L, false, 1L);

        assertThat(alumno.isActivo()).isFalse();
        org.mockito.Mockito.verify(eventPublisher).publishEvent(
                new edu.upc.sistemas.edututor.iam.domain.model.events.UsuarioDesactivadoEvent(2L, "ALUMNO"));
    }
}
