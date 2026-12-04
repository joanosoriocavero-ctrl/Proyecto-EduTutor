package edu.upc.sistemas.edututor.academic.domain.model.aggregates;

import edu.upc.sistemas.edututor.shared.domain.model.AuditableEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "curso")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Curso extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    @Column(nullable = false)
    private boolean activo;

    public Curso(String codigo, String nombre, String descripcion) {
        actualizar(codigo, nombre, descripcion);
        this.activo = true;
    }

    public void actualizar(String codigo, String nombre, String descripcion) {
        this.codigo = codigo.trim().toUpperCase();
        this.nombre = nombre.trim();
        this.descripcion = descripcion == null || descripcion.isBlank() ? null : descripcion.trim();
    }

    public void activar() {
        this.activo = true;
    }

    public void desactivar() {
        this.activo = false;
    }
}
