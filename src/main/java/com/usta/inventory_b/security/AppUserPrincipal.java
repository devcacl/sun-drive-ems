package com.usta.inventory_b.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;

/**
 * Logged-in user. Besides the email and password hash it carries the user id and display name,
 * so controllers can use the seller of a sale without another database lookup.
 */
public class AppUserPrincipal extends User {

    private final Long cedula;
    private final String fullName;
    private final String roleName;

    public AppUserPrincipal(Long cedula, String email, String passwordHash, boolean enabled,
                            String fullName, String roleName,
                            Collection<? extends GrantedAuthority> authorities) {
        super(email, passwordHash, enabled, true, true, true, authorities);
        this.cedula = cedula;
        this.fullName = fullName;
        this.roleName = roleName;
    }

    public Long getCedula() {
        return cedula;
    }

    public String getFullName() {
        return fullName;
    }

    public String getRoleName() {
        return roleName;
    }

    public boolean hasRole(AppRole role) {
        return getAuthorities().stream().anyMatch(a -> role.authority().equals(a.getAuthority()));
    }
}
