package com.usta.inventory_b.security;

import com.usta.inventory_b.entities.UserEntity;
import com.usta.inventory_b.models.daos.UserDao;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Loads users by email for the login form. Inactive users are returned as disabled, so Spring
 * Security rejects them even when the password is correct.
 */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final UserDao userDao;

    public AppUserDetailsService(UserDao userDao) {
        this.userDao = userDao;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        UserEntity user = userDao.findByEmailIgnoreCase(email == null ? "" : email.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));

        String roleName = user.getRol() != null ? user.getRol().getRol() : null;
        List<SimpleGrantedAuthority> authorities = AppRole.fromRoleName(roleName)
                .map(role -> List.of(new SimpleGrantedAuthority(role.authority())))
                .orElse(List.of());

        return new AppUserPrincipal(
                user.getCedula(),
                user.getEmail(),
                user.getPassword(),
                user.isEstadoUsuario(),
                user.getNombreUsuario() + " " + user.getApellidoUsuario(),
                roleName,
                authorities);
    }
}
