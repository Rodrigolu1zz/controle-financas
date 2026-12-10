package com.financas.dashboard;

import com.financas.dashboard.dto.DashboardResumoResponse;
import com.financas.shared.UsuarioAutenticado;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/resumo")
    public DashboardResumoResponse obterResumo(@RequestParam(defaultValue = "6") int meses) {
        return dashboardService.obterResumo(UsuarioAutenticado.id(), meses);
    }
}