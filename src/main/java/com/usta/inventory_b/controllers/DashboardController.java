package com.usta.inventory_b.controllers;

import com.usta.inventory_b.entities.ProductEntity;
import com.usta.inventory_b.models.services.DashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;

@Controller
public class DashboardController {
    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("data", dashboardService.load(LocalDate.now()));
        model.addAttribute("lowStockThreshold", ProductEntity.LOW_STOCK_THRESHOLD);
        model.addAttribute("activeMenu", "dashboard");
        return "dashboard";
    }
}
