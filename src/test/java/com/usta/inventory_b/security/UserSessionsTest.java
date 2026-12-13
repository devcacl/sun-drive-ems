package com.usta.inventory_b.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.session.SessionRegistryImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UserSessionsTest {

    private static AppUserPrincipal principal(Long cedula, String email) {
        return new AppUserPrincipal(cedula, email, "hash", true, "Test User", "ADMIN",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    @Test
    void expiresEverySessionOfTheChangedUserAndNoOtherSession() {
        SessionRegistryImpl registry = new SessionRegistryImpl();
        AppUserPrincipal changed = principal(1L, "ana@example.com");
        AppUserPrincipal other = principal(2L, "luis@example.com");
        registry.registerNewSession("a1", changed);
        registry.registerNewSession("a2", changed);
        registry.registerNewSession("b1", other);

        new UserSessions(registry).expireAll(1L);

        assertThat(registry.getSessionInformation("a1").isExpired()).isTrue();
        assertThat(registry.getSessionInformation("a2").isExpired()).isTrue();
        assertThat(registry.getSessionInformation("b1").isExpired()).isFalse();
    }
}
