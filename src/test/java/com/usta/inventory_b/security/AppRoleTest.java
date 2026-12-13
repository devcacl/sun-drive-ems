package com.usta.inventory_b.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AppRoleTest {

    @Test
    void mapsStoredRoleNamesInEnglishOrSpanish() {
        assertThat(AppRole.fromRoleName("Admin")).contains(AppRole.ADMIN);
        assertThat(AppRole.fromRoleName(" administrador ")).contains(AppRole.ADMIN);
        assertThat(AppRole.fromRoleName("Seller")).contains(AppRole.VENDEDOR);
        assertThat(AppRole.fromRoleName("VENDEDOR")).contains(AppRole.VENDEDOR);
        assertThat(AppRole.fromRoleName("Client")).isEmpty();
        assertThat(AppRole.fromRoleName(null)).isEmpty();
    }
}
