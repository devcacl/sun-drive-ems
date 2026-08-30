package com.usta.inventory_b.controllers;

import com.usta.inventory_b.entities.SaleEntity;
import com.usta.inventory_b.models.services.ProductService;
import com.usta.inventory_b.models.services.SaleService;
import com.usta.inventory_b.models.services.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.math.BigDecimal;
import java.util.List;

@Controller
public class DashboardController {
    private final ProductService productService;
    private final UserService userService;
    private final SaleService saleService;

    public DashboardController(ProductService productService, UserService userService, SaleService saleService) {
        this.productService = productService;
        this.userService = userService;
        this.saleService = saleService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        List<SaleEntity> sales = saleService.listAll();
        BigDecimal revenue = sales.stream().map(SaleEntity::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("productCount", productService.ListAll().size());
        model.addAttribute("userCount", userService.listAllUsers().size());
        model.addAttribute("saleCount", sales.size());
        model.addAttribute("revenue", revenue);
        model.addAttribute("recentSales", sales.stream().sorted((a, b) -> b.getIdVenta().compareTo(a.getIdVenta())).limit(5).toList());
        model.addAttribute("activeMenu", "dashboard");
        return "dashboard";
    }
}
