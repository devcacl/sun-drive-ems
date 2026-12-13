package com.usta.inventory_b.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Exposes the logged-in user to every view, so the sidebar can show the user's name and only
 * the menu entries their role may use.
 */
@ControllerAdvice
public class CurrentUserAdvice {

    @ModelAttribute
    public void addCurrentUser(Model model) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        AppUserPrincipal principal = authentication != null
                && authentication.getPrincipal() instanceof AppUserPrincipal p ? p : null;

        model.addAttribute("currentUser", principal);
        model.addAttribute("isAuthenticated", principal != null);
        model.addAttribute("isAdmin", principal != null && principal.hasRole(AppRole.ADMIN));
        model.addAttribute("isSeller", principal != null && principal.hasRole(AppRole.VENDEDOR));
    }
}
