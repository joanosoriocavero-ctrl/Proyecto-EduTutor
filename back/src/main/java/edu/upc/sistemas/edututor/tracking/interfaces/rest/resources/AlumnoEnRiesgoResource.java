package edu.upc.sistemas.edututor.tracking.interfaces.rest.resources;

import java.util.List;

public record AlumnoEnRiesgoResource(AlumnoResumenResource alumno, int totalAlertasActivas,
                                     List<AlertaRiesgoResource> alertas) {
}
