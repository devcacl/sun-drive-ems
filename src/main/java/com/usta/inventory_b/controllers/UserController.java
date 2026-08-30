package com.usta.inventory_b.controllers;

import com.usta.inventory_b.entities.UserEntity;
import com.usta.inventory_b.models.services.RoleService;
import com.usta.inventory_b.models.services.UserService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/users")
public class UserController {
    private final UserService userService;
    private final RoleService roleService;

    public UserController(UserService userService, RoleService roleService) {
        this.userService = userService;
        this.roleService = roleService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String query, Model model) {
        List<UserEntity> users = userService.listAllUsers();
        if (query != null && !query.isBlank()) {
            String term = query.toLowerCase();
            users = users.stream().filter(user -> user.getCedula().toString().contains(term)
                    || user.getNombreUsuario().toLowerCase().contains(term)
                    || user.getApellidoUsuario().toLowerCase().contains(term)
                    || user.getEmail().toLowerCase().contains(term)).toList();
        }
        model.addAttribute("users", users);
        model.addAttribute("query", query);
        model.addAttribute("activeMenu", "users");
        return "users/listUsers";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("user", new UserEntity());
        prepareForm(model, "Create user", "/users/new", "Save", false);
        return "users/userForm";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("user") UserEntity user, BindingResult result,
                         Model model, RedirectAttributes redirectAttributes) {
        prepareForm(model, "Create user", "/users/new", "Save", false);
        if (user.getRol() == null || user.getRol().getIdRol() == null) {
            result.rejectValue("rol", "role.required", "Select a role.");
        }
        if (user.getEmail() != null && userService.existsByEmail(user.getEmail())) {
            result.rejectValue("email", "email.duplicate", "This email is already registered.");
        }
        if (result.hasErrors()) return "users/userForm";
        try {
            userService.save(user);
        } catch (DataIntegrityViolationException exception) {
            result.reject("user.save", "The user could not be saved. Verify the entered data.");
            return "users/userForm";
        }
        redirectAttributes.addFlashAttribute("mensajeExito", "User created successfully");
        return "redirect:/users";
    }

    @GetMapping("/detail/{cedula}")
    public String detail(@PathVariable Long cedula, Model model) {
        model.addAttribute("user", userService.findByCedula(cedula));
        model.addAttribute("activeMenu", "users");
        return "users/detailUser";
    }

    @GetMapping("/edit/{cedula}")
    public String editForm(@PathVariable Long cedula, Model model) {
        model.addAttribute("user", userService.findByCedula(cedula));
        prepareForm(model, "Edit user", "/users/edit/" + cedula, "Update", true);
        return "users/userForm";
    }

    @PostMapping("/edit/{cedula}")
    public String update(@PathVariable Long cedula, @Valid @ModelAttribute("user") UserEntity user,
                         BindingResult result, Model model, RedirectAttributes redirectAttributes) {
        UserEntity existing = userService.findByCedula(cedula);
        prepareForm(model, "Edit user", "/users/edit/" + cedula, "Update", true);
        if (user.getRol() == null || user.getRol().getIdRol() == null) {
            result.rejectValue("rol", "role.required", "Select a role.");
        }
        if (user.getEmail() != null && userService.existsByEmail(user.getEmail())
                && !existing.getEmail().equalsIgnoreCase(user.getEmail())) {
            result.rejectValue("email", "email.duplicate", "This email is already registered.");
        }
        if (result.hasErrors()) {
            user.setCedula(cedula);
            return "users/userForm";
        }
        existing.setNombreUsuario(user.getNombreUsuario());
        existing.setApellidoUsuario(user.getApellidoUsuario());
        existing.setEmail(user.getEmail());
        existing.setPassword(user.getPassword());
        existing.setEstadoUsuario(user.isEstadoUsuario());
        existing.setRol(user.getRol());
        try {
            userService.save(existing);
        } catch (DataIntegrityViolationException exception) {
            result.reject("user.duplicate", "The email is already registered.");
            user.setCedula(cedula);
            return "users/userForm";
        }
        redirectAttributes.addFlashAttribute("mensajeExito", "User updated successfully");
        return "redirect:/users";
    }

    @GetMapping("/delete/{cedula}")
    public String delete(@PathVariable Long cedula, RedirectAttributes redirectAttributes) {
        try {
            userService.delete(cedula);
            redirectAttributes.addFlashAttribute("mensajeExito", "User deleted successfully");
        } catch (DataIntegrityViolationException exception) {
            redirectAttributes.addFlashAttribute("mensajeError", "This user cannot be deleted because it has sales.");
        }
        return "redirect:/users";
    }

    private void prepareForm(Model model, String title, String action, String submit, boolean editing) {
        model.addAttribute("roles", roleService.listAll());
        model.addAttribute("title", title);
        model.addAttribute("formAction", action);
        model.addAttribute("submitLabel", submit);
        model.addAttribute("editing", editing);
        model.addAttribute("activeMenu", "users");
    }
}
