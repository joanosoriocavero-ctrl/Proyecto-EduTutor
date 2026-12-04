package edu.upc.sistemas.edututor.tracking.interfaces.rest;

import edu.upc.sistemas.edututor.tracking.application.internal.queryservices.TrackingDashboardQueryService;
import edu.upc.sistemas.edututor.tracking.interfaces.rest.resources.TrackingDashboardResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tracking/dashboard")
public class TrackingDashboardController {

    private final TrackingDashboardQueryService dashboardQueryService;

    public TrackingDashboardController(TrackingDashboardQueryService dashboardQueryService) {
        this.dashboardQueryService = dashboardQueryService;
    }

    @GetMapping
    public ResponseEntity<TrackingDashboardResource> obtenerDashboard() {
        return ResponseEntity.ok(dashboardQueryService.obtenerResumen());
    }
}