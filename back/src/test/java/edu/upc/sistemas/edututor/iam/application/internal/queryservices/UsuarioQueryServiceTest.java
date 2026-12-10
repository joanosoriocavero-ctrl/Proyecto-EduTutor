package edu.upc.sistemas.edututor.iam.application.internal.queryservices;

import edu.upc.sistemas.edututor.academic.interfaces.acl.AlumnoInfo;
import edu.upc.sistemas.edututor.academic.interfaces.acl.TutorInfo;
import edu.upc.sistemas.edututor.iam.application.internal.outboundservices.acl.ExternalAcademicService;
import edu.upc.sistemas.edututor.iam.application.internal.queryservices.UsuarioQueryService.UsuarioDetalle;
import edu.upc.sistemas.edututor.iam.domain.model.aggregates.Usuario;
import edu.upc.sistemas.edututor.iam.domain.model.valueobjects.Rol;
import edu.upc.sistemas.edututor.iam.infrastructure.persistence.jpa.repositories.UsuarioRepository;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UsuarioQueryServiceTest {

    @Mock UsuarioRepository usuarioRepository;
    @Mock ExternalAcademicService externalAcademicService;
    @InjectMocks UsuarioQueryService service;

    Usuario coord;
    Usuario ana;
    Usuario luis;

    private static Usuario usuario(long id, String nombres, String apellidos, String email, Rol rol) {
        Usuario u = new Usuario(nombres, apellidos, email, "hash", rol);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @BeforeEach
    void setUp() {
        coord = usuario(1L, "Carla", "Díaz", "coordinador@horizonte.edu.pe", Rol.COORDINADOR);
        ana = usuario(2L, "Ana", "Pérez", "ana.perez@horizonte.edu.pe", Rol.ALUMNO);
        luis = usuario(3L, "Luis", "Ramos", "lramos@horizonte.edu.pe", Rol.TUTOR);
        luis.desactivar();
        when(usuarioRepository.findAll(any(Sort.class))).thenReturn(List.of(coord, ana, luis));
        when(externalAcademicService.fetchAlumno(2L)).thenReturn(Optional.of(
                new AlumnoInfo(10L, 2L, "A2026001", "Ana Pérez", ana.getEmail(), "Computación", 3, true)));
        when(externalAcademicService.fetchTutor(3L)).thenReturn(Optional.of(
                new TutorInfo(20L, 3L, "Luis Ramos", luis.getEmail(), "Matemática", 10, false, Set.of())));
    }

    private static List<Usuario> usuarios(List<UsuarioDetalle> detalles) {
        return detalles.stream().map(UsuarioDetalle::usuario).toList();
    }

    @Test
    void sinFiltros_devuelveTodosConSuPerfil() {
        var detalles = service.findAll(null, null, null);

        assertThat(usuarios(detalles)).containsExactly(coord, ana, luis);
        assertThat(detalles.get(0).alumno()).isNull();
        assertThat(detalles.get(0).tutor()).isNull();
        assertThat(detalles.get(1).alumno().codigo()).isEqualTo("A2026001");
        assertThat(detalles.get(2).tutor().especialidad()).isEqualTo("Matemática");
    }

    @Test
    void filtraPorRol() {
        assertThat(usuarios(service.findAll(Rol.ALUMNO, null, ""))).containsExactly(ana);
    }

    @Test
    void filtraPorEstado() {
        assertThat(usuarios(service.findAll(null, false, null))).containsExactly(luis);
        assertThat(usuarios(service.findAll(null, true, null))).containsExactly(coord, ana);
    }

    @Test
    void buscaPorNombreCompletoSinDistinguirMayusculas() {
        assertThat(usuarios(service.findAll(null, null, " ANA PÉ "))).containsExactly(ana);
    }

    @Test
    void buscaPorCorreo() {
        assertThat(usuarios(service.findAll(null, null, "lramos@"))).containsExactly(luis);
    }

    @Test
    void combinaFiltrosSinResultados() {
        assertThat(service.findAll(Rol.TUTOR, true, null)).isEmpty();
    }

    @Test
    void alumnoSinPerfilAcademico_devuelvePerfilNulo() {
        when(externalAcademicService.fetchAlumno(2L)).thenReturn(Optional.empty());
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(ana));

        assertThat(service.findById(2L).alumno()).isNull();
    }

    @Test
    void findById_inexistente_lanzaNotFound() {
        when(usuarioRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(9L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
