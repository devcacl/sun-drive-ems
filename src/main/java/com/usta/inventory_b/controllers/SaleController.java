package com.usta.inventory_b.controllers;

import com.usta.inventory_b.entities.SaleEntity;
import com.usta.inventory_b.exceptions.BusinessException;
import com.usta.inventory_b.models.dto.SaleForm;
import com.usta.inventory_b.models.dto.SaleLineRequest;
import com.usta.inventory_b.models.services.ProductService;
import com.usta.inventory_b.models.services.SaleService;
import com.usta.inventory_b.security.AppRole;
import com.usta.inventory_b.security.AppUserPrincipal;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Objects;

@Controller
@RequestMapping("/sales")
public class SaleController {
    private final SaleService saleService;
    private final ProductService productService;

    public SaleController(SaleService saleService, ProductService productService) {
        this.saleService = saleService;
        this.productService = productService;
    }

    /** Admins see every sale; a seller sees the sales they registered. */
    @GetMapping
    public String list(Model model, @AuthenticationPrincipal AppUserPrincipal currentUser) {
        boolean admin = currentUser.hasRole(AppRole.ADMIN);
        model.addAttribute("sales", admin ? saleService.listAll() : saleService.listBySeller(currentUser.getCedula()));
        model.addAttribute("activeMenu", "sales");
        return "sales/listSales";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        SaleForm form = new SaleForm();
        form.getLines().add(new SaleLineRequest());
        model.addAttribute("saleForm", form);
        prepareForm(model);
        return "sales/newSale";
    }

    @PostMapping("/new")
    public String register(@ModelAttribute("saleForm") SaleForm saleForm, BindingResult bindingResult,
                           @AuthenticationPrincipal AppUserPrincipal currentUser,
                           Model model, RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return showFormWithError(saleForm, "Review the products and quantities entered.", model);
        }
        SaleEntity sale;
        try {
            sale = saleService.registerSale(currentUser.getCedula(), saleForm.getLines());
        } catch (BusinessException exception) {
            return showFormWithError(saleForm, exception.getMessage(), model);
        }
        redirectAttributes.addFlashAttribute("mensajeExito", "Sale #" + sale.getIdVenta() + " registered successfully");
        return "redirect:/sales/detail/" + sale.getIdVenta();
    }

    @GetMapping("/detail/{id}")
    public String detail(@PathVariable Long id, Model model, @AuthenticationPrincipal AppUserPrincipal currentUser) {
        SaleEntity sale = saleService.viewDetail(id);
        if (!currentUser.hasRole(AppRole.ADMIN)
                && !Objects.equals(sale.getUsuario().getCedula(), currentUser.getCedula())) {
            // Sellers may only open their own sales; guessing another id must not reveal it.
            throw new AccessDeniedException("Not your sale");
        }
        model.addAttribute("sale", sale);
        model.addAttribute("activeMenu", "sales");
        return "sales/detailSale";
    }

    /** Cancelling ("anular") keeps the sale for the history and puts its units back in stock. */
    @PostMapping("/cancel/{id}")
    public String cancel(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            saleService.cancelSale(id);
            redirectAttributes.addFlashAttribute("mensajeExito", "Sale #" + id + " cancelled and stock restored");
        } catch (BusinessException exception) {
            redirectAttributes.addFlashAttribute("mensajeError", exception.getMessage());
        }
        return "redirect:/sales/detail/" + id;
    }

    private String showFormWithError(SaleForm saleForm, String message, Model model) {
        if (saleForm.getLines().isEmpty()) {
            saleForm.getLines().add(new SaleLineRequest());
        }
        prepareForm(model);
        model.addAttribute("mensajeError", message);
        return "sales/newSale";
    }

    private void prepareForm(Model model) {
        model.addAttribute("products", productService.findSellable());
        model.addAttribute("activeMenu", "sales");
    }
}
