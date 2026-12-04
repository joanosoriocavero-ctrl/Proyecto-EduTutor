package edu.upc.sistemas.edututor.iam.domain.model.aggregates;

import edu.upc.sistemas.edututor.iam.domain.model.valueobjects.Rol;
import edu.upc.sistemas.edututor.shared.domain.model.AuditableEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "usuario")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Usuario extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombres;

    @Column(nullable = false, length = 100)
    private String apellidos;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;

    @Column(nullable = false)
    private boolean activo;

    public Usuario(String nombres, String apellidos, String email, String passwordHash, Rol rol) {
        actualizarDatos(nombres, apellidos, email);
        this.passwordHash = passwordHash;
        this.rol = rol;
        this.activo = true;
    }

    public void actualizarDatos(String nombres, String apellidos, String email) {
        this.nombres = nombres.trim();
        this.apellidos = apellidos.trim();
        this.email = email.trim().toLowerCase();
    }

    public void cambiarPassword(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String nombreCompleto() {
        return nombres + " " + apellidos;
    }

    public void activar() {
        this.activo = true;
    }

    public void desactivar() {
        this.activo = false;
    }
}
