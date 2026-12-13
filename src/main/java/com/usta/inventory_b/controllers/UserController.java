package com.usta.inventory_b.controllers;

import com.usta.inventory_b.entities.UserEntity;
import com.usta.inventory_b.models.services.RoleService;
import com.usta.inventory_b.models.services.UserService;
import com.usta.inventory_b.security.AppUserPrincipal;
import com.usta.inventory_b.security.UserSessions;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.SmartValidator;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Objects;

@Controller
@RequestMapping("/users")
public class UserController {
    static final int MIN_PASSWORD_LENGTH = 8;

    private final UserService userService;
    private final RoleService roleService;
    private final SmartValidator validator;
    private final UserSessions userSessions;

    public UserController(UserService userService, RoleService roleService, SmartValidator validator,
                          UserSessions userSessions) {
        this.userService = userService;
        this.roleService = roleService;
        this.validator = validator;
        this.userSessions = userSessions;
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
        checkPasswordLength(user.getPassword(), result);
        if (result.hasErrors()) {
            user.setPassword(null);
            return "users/userForm";
        }
        try {
            user.setRol(roleService.findById(user.getRol().getIdRol()));
            userService.save(user);
        } catch (DataIntegrityViolationException exception) {
            result.reject("user.save", "The user could not be saved. Verify the entered data.");
            user.setPassword(null);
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
        model.addAttribute("user", formCopyOf(userService.findByCedula(cedula)));
        prepareForm(model, "Edit user", "/users/edit/" + cedula, "Update", true);
        return "users/userForm";
    }

    /**
     * Validation runs by hand here instead of with @Valid: a blank password on the edit form
     * means "keep the current one", so the stored hash is copied in before the entity rules
     * (which require a password) are checked.
     */
    @PostMapping("/edit/{cedula}")
    public String update(@PathVariable Long cedula, @ModelAttribute("user") UserEntity user,
                         BindingResult result, Model model, RedirectAttributes redirectAttributes,
                         @AuthenticationPrincipal AppUserPrincipal currentUser) {
        UserEntity existing = userService.findByCedula(cedula);
        prepareForm(model, "Edit user", "/users/edit/" + cedula, "Update", true);

        boolean keepPassword = user.getPassword() == null || user.getPassword().isBlank();
        if (keepPassword) {
            user.setPassword(existing.getPassword());
        } else {
            checkPasswordLength(user.getPassword(), result);
        }
        validator.validate(user, result);

        if (user.getRol() == null || user.getRol().getIdRol() == null) {
            result.rejectValue("rol", "role.required", "Select a role.");
        }
        if (user.getEmail() != null && userService.existsByEmail(user.getEmail())
                && !existing.getEmail().equalsIgnoreCase(user.getEmail().trim())) {
            result.rejectValue("email", "email.duplicate", "This email is already registered.");
        }
        boolean editingSelf = currentUser != null && Objects.equals(currentUser.getCedula(), cedula);
        if (editingSelf && !user.isEstadoUsuario()) {
            result.reject("user.self", "You cannot deactivate your own account.");
        }
        if (editingSelf && user.getRol() != null && user.getRol().getIdRol() != null
                && !Objects.equals(existing.getRol().getIdRol(), user.getRol().getIdRol())) {
            result.reject("user.self", "You cannot change your own role.");
        }
        if (result.hasErrors()) {
            user.setCedula(cedula);
            user.setPassword(null);
            return "users/userForm";
        }
        // Anything that changes how this user logs in or what they may do ends their open
        // sessions, so the change applies at once instead of at their next login.
        boolean accessChanged = existing.isEstadoUsuario() != user.isEstadoUsuario()
                || !Objects.equals(existing.getRol().getIdRol(), user.getRol().getIdRol())
                || !existing.getEmail().equalsIgnoreCase(user.getEmail().trim())
                || !keepPassword;
        existing.setNombreUsuario(user.getNombreUsuario());
        existing.setApellidoUsuario(user.getApellidoUsuario());
        existing.setEmail(user.getEmail());
        existing.setPassword(user.getPassword());
        existing.setEstadoUsuario(user.isEstadoUsuario());
        existing.setRol(roleService.findById(user.getRol().getIdRol()));
        try {
            userService.save(existing);
        } catch (DataIntegrityViolationException exception) {
            result.reject("user.duplicate", "The email is already registered.");
            user.setCedula(cedula);
            user.setPassword(null);
            return "users/userForm";
        }
        if (accessChanged) {
            userSessions.expireAll(cedula);
        }
        redirectAttributes.addFlashAttribute("mensajeExito", "User updated successfully");
        return "redirect:/users";
    }

    /** Activating or inactivating keeps the user and their sales history; inactive users cannot log in. */
    @PostMapping("/toggle/{cedula}")
    public String toggleStatus(@PathVariable Long cedula, RedirectAttributes redirectAttributes,
                               @AuthenticationPrincipal AppUserPrincipal currentUser) {
        if (currentUser != null && Objects.equals(currentUser.getCedula(), cedula)) {
            redirectAttributes.addFlashAttribute("mensajeError", "You cannot deactivate your own account.");
            return "redirect:/users";
        }
        UserEntity user = userService.toggleStatus(cedula);
        userSessions.expireAll(cedula);
        redirectAttributes.addFlashAttribute("mensajeExito",
                user.isEstadoUsuario() ? "User activated" : "User deactivated");
        return "redirect:/users";
    }

    @PostMapping("/delete/{cedula}")
    public String delete(@PathVariable Long cedula, RedirectAttributes redirectAttributes,
                         @AuthenticationPrincipal AppUserPrincipal currentUser) {
        if (currentUser != null && Objects.equals(currentUser.getCedula(), cedula)) {
            redirectAttributes.addFlashAttribute("mensajeError", "You cannot delete your own account.");
            return "redirect:/users";
        }
        try {
            userService.delete(cedula);
            userSessions.expireAll(cedula);
            redirectAttributes.addFlashAttribute("mensajeExito", "User deleted successfully");
        } catch (DataIntegrityViolationException exception) {
            redirectAttributes.addFlashAttribute("mensajeError",
                    "This user has sales and cannot be deleted. Deactivate it instead.");
        }
        return "redirect:/users";
    }

    /**
     * The form gets a copy, never the loaded entity: the entity is still managed by JPA, and
     * clearing its password for the form could be saved to the database by a later flush.
     * The copy also leaves the password empty, so the hash never reaches the browser.
     */
    private UserEntity formCopyOf(UserEntity user) {
        UserEntity copy = new UserEntity();
        copy.setCedula(user.getCedula());
        copy.setNombreUsuario(user.getNombreUsuario());
        copy.setApellidoUsuario(user.getApellidoUsuario());
        copy.setEmail(user.getEmail());
        copy.setEstadoUsuario(user.isEstadoUsuario());
        copy.setRol(user.getRol());
        return copy;
    }

    private void checkPasswordLength(String password, BindingResult result) {
        if (password != null && !password.isBlank() && password.length() < MIN_PASSWORD_LENGTH) {
            result.rejectValue("password", "password.short",
                    "The password must have at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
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
