package backend.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import backend.model.Dashboard;
import backend.service.DashboardService;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Dashboard", description = "Indicadores generales del negocio")
@RestController
@CrossOrigin(origins = "http://localhost:4200")
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @Operation(summary = "Obtener indicadores",
            description = "Total de productos, productos con stock bajo, ventas de hoy y ventas del mes. ADMINISTRADOR y EMPLEADO.")
    @GetMapping
    public Dashboard obtenerDashboard() {
        return dashboardService.obtenerDatosDashboard();
    }
}