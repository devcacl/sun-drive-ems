package com.usta.inventory_b.models.services;

import com.usta.inventory_b.entities.UserEntity;
import com.usta.inventory_b.models.daos.ProductDao;
import com.usta.inventory_b.models.daos.RoleDao;
import com.usta.inventory_b.security.PasswordHashes;
import com.usta.inventory_b.support.TestData;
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
class UserServiceImplTest {

    @Autowired UserService userService;
    @Autowired ProductDao productDao;
    @Autowired RoleDao roleDao;
    @Autowired PasswordEncoder passwordEncoder;

    @Test
    void savingHashesPlainPasswordsOnceAndNeverTwice() {
        UserEntity user = new TestData(productDao, roleDao, userService).seller();
        String hash = user.getPassword();

        assertThat(PasswordHashes.isBcrypt(hash)).isTrue();
        assertThat(passwordEncoder.matches(TestData.PASSWORD, hash)).isTrue();

        userService.save(user);
        assertThat(user.getPassword()).isEqualTo(hash);
    }

    @Test
    void toggleStatusSwitchesBetweenActiveAndInactive() {
        UserEntity user = new TestData(productDao, roleDao, userService).seller();

        assertThat(userService.toggleStatus(user.getCedula()).isEstadoUsuario()).isFalse();
        assertThat(userService.toggleStatus(user.getCedula()).isEstadoUsuario()).isTrue();
    }
}
