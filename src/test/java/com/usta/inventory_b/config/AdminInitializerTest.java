package com.usta.inventory_b.config;

import com.usta.inventory_b.entities.UserEntity;
import com.usta.inventory_b.models.daos.RoleDao;
import com.usta.inventory_b.models.daos.UserDao;
import com.usta.inventory_b.models.services.UserService;
import com.usta.inventory_b.security.PasswordHashes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminInitializerTest {

    @Autowired UserDao userDao;
    @Autowired RoleDao roleDao;
    @Autowired UserService userService;
    @Autowired PasswordEncoder passwordEncoder;

    private final AdminInitializer initializer = new AdminInitializer();

    @BeforeEach
    void startWithoutUsers() {
        // The test transaction is rolled back, so this only affects this test.
        userDao.deleteAll();
    }

    @Test
    void createsAnAdminFromTheEnvironmentOnlyWhenThereAreNoUsers() throws Exception {
        initializer.createDefaultAdmin(userDao, roleDao, userService, "Boss@Test.local", "first-pass-123").run(null);

        UserEntity admin = userDao.findByEmailIgnoreCase("boss@test.local").orElseThrow();
        assertThat(admin.getRol().getRol()).isEqualToIgnoringCase("Admin");
        assertThat(PasswordHashes.isBcrypt(admin.getPassword())).isTrue();
        assertThat(passwordEncoder.matches("first-pass-123", admin.getPassword())).isTrue();

        initializer.createDefaultAdmin(userDao, roleDao, userService, "other@test.local", "second-pass-123").run(null);
        assertThat(userDao.count()).isEqualTo(1);
    }

    @Test
    void doesNothingWithoutCredentials() throws Exception {
        initializer.createDefaultAdmin(userDao, roleDao, userService, "", "").run(null);
        assertThat(userDao.count()).isZero();
    }
}
