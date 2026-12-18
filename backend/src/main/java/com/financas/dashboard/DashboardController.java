package com.financas.dashboard;

import com.financas.dashboard.dto.DashboardInsightResponse;
import com.financas.dashboard.dto.DashboardPrevisaoResponse;
import com.financas.dashboard.dto.DashboardResumoResponse;
import com.financas.shared.UsuarioAutenticado;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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

    @GetMapping("/previsao")
    public DashboardPrevisaoResponse obterPrevisao(@RequestParam(defaultValue = "3") int meses) {
        return dashboardService.obterPrevisao(UsuarioAutenticado.id(), meses);
    }

    @GetMapping("/insights")
    public List<DashboardInsightResponse> gerarInsights() {
        return dashboardService.gerarInsights(UsuarioAutenticado.id());
    }
}