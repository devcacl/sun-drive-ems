package com.usta.inventory_b.security;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;

/**
 * The two application roles from the requirements table.
 *
 * <p>Role rows in the database keep their own display names ("Admin", "Seller"), so this enum
 * maps those names to a stable Spring Security authority. English and Spanish spellings are both
 * accepted so existing data keeps working whichever name was used.</p>
 */
public enum AppRole {
    ADMIN,
    VENDEDOR;

    public String authority() {
        return "ROLE_" + name();
    }

    public static Optional<AppRole> fromRoleName(String roleName) {
        if (roleName == null) {
            return Optional.empty();
        }
        String normalized = Normalizer.normalize(roleName.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "admin", "administrator", "administrador" -> Optional.of(ADMIN);
            case "seller", "vendedor", "vendor" -> Optional.of(VENDEDOR);
            default -> Optional.empty();
        };
    }
}
