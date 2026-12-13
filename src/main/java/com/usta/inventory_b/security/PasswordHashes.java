package com.usta.inventory_b.security;

import java.util.regex.Pattern;

/** Tells a BCrypt hash apart from a password that was stored as plain text by older versions. */
public final class PasswordHashes {

    private static final Pattern BCRYPT = Pattern.compile("^\\$2[aby]?\\$\\d{2}\\$[./A-Za-z0-9]{53}$");

    private PasswordHashes() {
    }

    public static boolean isBcrypt(String value) {
        return value != null && BCRYPT.matcher(value).matches();
    }
}
