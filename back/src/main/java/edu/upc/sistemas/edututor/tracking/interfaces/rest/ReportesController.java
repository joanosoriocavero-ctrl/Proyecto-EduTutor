package edu.upc.sistemas.edututor.tracking.interfaces.rest;

import edu.upc.sistemas.edututor.tracking.application.internal.queryservices.DashboardQueryService;
import edu.upc.sistemas.edututor.tracking.interfaces.rest.resources.DashboardResource;
import edu.upc.sistemas.edututor.tracking.interfaces.rest.transform.TrackingResourceAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping(value = "/api/v1/reportes", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('COORDINADOR')")
@Tag(name = "Reportes", description = "HU15 - Dashboard de indicadores")
public class ReportesController {

    private final DashboardQueryService dashboardQueryService;

    public ReportesController(DashboardQueryService dashboardQueryService) {
        this.dashboardQueryService = dashboardQueryService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Indicadores del rango (por defecto, últimos 30 días)")
    public DashboardResource dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return TrackingResourceAssembler.toResource(dashboardQueryService.obtener(desde, hasta));
    }
}
