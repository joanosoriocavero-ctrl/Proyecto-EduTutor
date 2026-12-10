package edu.upc.sistemas.edututor.iam.application.internal.commandservices;

import edu.upc.sistemas.edututor.iam.application.internal.outboundservices.HashingService;
import edu.upc.sistemas.edututor.iam.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.iam.domain.model.aggregates.Usuario;
import edu.upc.sistemas.edututor.iam.domain.model.commands.CreateUsuarioCommand;
import edu.upc.sistemas.edututor.iam.domain.model.commands.DatosAlumno;
import edu.upc.sistemas.edututor.iam.domain.model.commands.DatosTutor;
import edu.upc.sistemas.edututor.iam.domain.model.commands.UpdateUsuarioCommand;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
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

    private Usuario usuario(long id, Rol rol) {
        Usuario u = new Usuario("Nombre", "Apellido", "u" + id + "@horizonte.edu.pe", "h", rol);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @Test
    void crearAlumno_sinDatosDeAlumno_lanzaBusinessRule() {
        var cmd = new CreateUsuarioCommand("Ana", "Pérez", "ana@horizonte.edu.pe", "Clave2026", Rol.ALUMNO, null, null);

        assertThatThrownBy(() -> service.handle(cmd))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("datos del alumno");
        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void crearCoordinador_noCreaPerfilAcademico() {
        var cmd = new CreateUsuarioCommand("Carla", "Díaz", "carla@horizonte.edu.pe", "Clave2026", Rol.COORDINADOR,
                null, null);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario u = service.handle(cmd);

        assertThat(u.getRol()).isEqualTo(Rol.COORDINADOR);
        verifyNoInteractions(externalAcademicService);
    }

    @Test
    void editarAlumno_actualizaDatosYPerfil() {
        Usuario alumno = usuario(2L, Rol.ALUMNO);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(alumno));
        when(usuarioRepository.existsByEmailIgnoreCaseAndIdNot("ana@horizonte.edu.pe", 2L)).thenReturn(false);
        var datos = new DatosAlumno("A2026001", "Industrial", 4);

        service.handle(new UpdateUsuarioCommand(2L, " Ana ", "Pérez", "ana@horizonte.edu.pe ", datos, null));

        assertThat(alumno.getNombres()).isEqualTo("Ana");
        assertThat(alumno.getEmail()).isEqualTo("ana@horizonte.edu.pe");
        verify(externalAcademicService).actualizarAlumno(2L, datos);
        verify(externalAcademicService, never()).actualizarTutor(any(), any());
    }

    @Test
    void editarTutor_ignoraDatosDeAlumnoYActualizaPerfilDeTutor() {
        Usuario tutor = usuario(3L, Rol.TUTOR);
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(tutor));
        var datosTutor = new DatosTutor("Física", 8);

        service.handle(new UpdateUsuarioCommand(3L, "Luis", "Ramos", "luis@horizonte.edu.pe",
                new DatosAlumno("A1", "C", 1), datosTutor));

        verify(externalAcademicService).actualizarTutor(3L, datosTutor);
        verify(externalAcademicService, never()).actualizarAlumno(any(), any());
    }

    @Test
    void editarSinDatosDePerfil_soloCambiaDatosBasicos() {
        Usuario alumno = usuario(2L, Rol.ALUMNO);
        Usuario tutor = usuario(3L, Rol.TUTOR);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(alumno));
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(tutor));

        service.handle(new UpdateUsuarioCommand(2L, "Ana", "Pérez", "ana@horizonte.edu.pe", null, null));
        service.handle(new UpdateUsuarioCommand(3L, "Luis", "Ramos", "luis@horizonte.edu.pe", null, null));

        verifyNoInteractions(externalAcademicService);
    }

    @Test
    void editar_correoDeOtroUsuario_lanzaConflict() {
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(usuario(2L, Rol.ALUMNO)));
        when(usuarioRepository.existsByEmailIgnoreCaseAndIdNot("LUIS@horizonte.edu.pe", 2L)).thenReturn(true);

        assertThatThrownBy(() -> service.handle(new UpdateUsuarioCommand(2L, "Ana", "Pérez", "LUIS@horizonte.edu.pe",
                null, null)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Ya existe un usuario con el correo luis@horizonte.edu.pe");
    }

    @Test
    void editar_usuarioInexistente_lanzaNotFound() {
        when(usuarioRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.handle(new UpdateUsuarioCommand(9L, "A", "B", "a@b.pe", null, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void activar_reactivaSinPublicarEvento() {
        Usuario alumno = usuario(2L, Rol.ALUMNO);
        alumno.desactivar();
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(alumno));

        service.cambiarEstado(2L, true, 1L);

        assertThat(alumno.isActivo()).isTrue();
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void activarPropiaCuenta_estaPermitido() {
        Usuario coord = usuario(1L, Rol.COORDINADOR);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(coord));

        service.cambiarEstado(1L, true, 1L);

        assertThat(coord.isActivo()).isTrue();
    }

    @Test
    void desactivarUsuarioYaInactivo_noRepiteElEvento() {
        Usuario tutor = usuario(3L, Rol.TUTOR);
        tutor.desactivar();
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(tutor));

        service.cambiarEstado(3L, false, 1L);

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void restablecerPassword_guardaElNuevoHash() {
        Usuario alumno = usuario(2L, Rol.ALUMNO);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(alumno));
        when(hashingService.encode("Nueva2026")).thenReturn("nuevo-hash");

        service.restablecerPassword(2L, "Nueva2026");

        assertThat(alumno.getPasswordHash()).isEqualTo("nuevo-hash");
    }
}
