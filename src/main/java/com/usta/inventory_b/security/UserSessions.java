package com.usta.inventory_b.security;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Ends the open sessions of one user.
 *
 * The role and the active flag are copied into the session at login. Without this, a user who
 * is deactivated, demoted or deleted while logged in would keep their old permissions until
 * they log out. Expired sessions are sent to the login page on their next request.
 */
@Component
public class UserSessions {

    private final SessionRegistry sessionRegistry;

    public UserSessions(SessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
    }

    public void expireAll(Long cedula) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (principal instanceof AppUserPrincipal user && Objects.equals(user.getCedula(), cedula)) {
                sessionRegistry.getAllSessions(principal, false).forEach(SessionInformation::expireNow);
            }
        }
    }
}
