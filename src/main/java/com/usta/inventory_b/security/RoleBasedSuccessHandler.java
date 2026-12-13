package com.usta.inventory_b.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;

/**
 * After login, send the user back to the page they asked for; if there is none, open the
 * starting page of their role: the dashboard for admins, the sales history for sellers.
 */
public class RoleBasedSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    @Override
    protected String determineTargetUrl(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(a -> AppRole.ADMIN.authority().equals(a.getAuthority()));
        return admin ? "/dashboard" : "/sales";
    }
}
