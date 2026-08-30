package com.usta.inventory_b.controllers;

import com.usta.inventory_b.entities.ProductEntity;
import com.usta.inventory_b.entities.SaleDetailEntity;
import com.usta.inventory_b.entities.SaleEntity;
import com.usta.inventory_b.models.services.ProductService;
import com.usta.inventory_b.models.services.SaleService;
import com.usta.inventory_b.models.services.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/sales")
public class SaleController {
    private final SaleService saleService;
    private final UserService userService;
    private final ProductService productService;

    public SaleController(SaleService saleService, UserService userService, ProductService productService) {
        this.saleService = saleService;
        this.userService = userService;
        this.productService = productService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("sales", saleService.listAll());
        model.addAttribute("activeMenu", "sales");
        return "sales/listSales";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        prepareForm(model);
        return "sales/newSale";
    }

    @PostMapping("/new")
    public String register(@RequestParam Long cedula, @RequestParam Long productId,
                           @RequestParam Integer quantity, Model model,
                           RedirectAttributes redirectAttributes) {
        try {
            if (quantity == null || quantity < 1) throw new IllegalArgumentException("Quantity must be at least 1.");
            SaleEntity sale = new SaleEntity();
            sale.setUsuario(userService.findByCedula(cedula));
            SaleDetailEntity detail = new SaleDetailEntity();
            ProductEntity product = productService.findById(productId);
            detail.setProducto(product);
            detail.setCantidad(quantity);
            sale.getDetalleVentas().add(detail);
            saleService.registerSale(sale);
        } catch (RuntimeException exception) {
            prepareForm(model);
            model.addAttribute("mensajeError", exception.getMessage());
            return "sales/newSale";
        }
        redirectAttributes.addFlashAttribute("mensajeExito", "Sale registered successfully");
        return "redirect:/sales";
    }

    @GetMapping("/detail/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("sale", saleService.viewDetail(id));
        model.addAttribute("activeMenu", "sales");
        return "sales/detailSale";
    }

    @GetMapping("/delete/{id}")
    public String cancel(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        saleService.cancelSale(id);
        redirectAttributes.addFlashAttribute("mensajeExito", "Sale cancelled and stock restored");
        return "redirect:/sales";
    }

    private void prepareForm(Model model) {
        model.addAttribute("users", userService.listAllUsers());
        model.addAttribute("products", productService.ListAll());
        model.addAttribute("activeMenu", "sales");
    }
}
