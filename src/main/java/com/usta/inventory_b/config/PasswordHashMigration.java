package com.usta.inventory_b.config;

import com.usta.inventory_b.entities.UserEntity;
import com.usta.inventory_b.models.daos.UserDao;
import com.usta.inventory_b.security.PasswordHashes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

/**
 * Before login existed, passwords were saved as plain text. Login now compares BCrypt hashes,
 * so this one-time step hashes any plain-text password left in the table. Users keep the
 * password they already had, and rows that are already hashed are skipped.
 */
@Configuration
public class PasswordHashMigration {

    private static final Logger log = LoggerFactory.getLogger(PasswordHashMigration.class);

    @Bean
    @Order(2)
    ApplicationRunner hashPlainTextPasswords(UserDao userDao, PasswordEncoder passwordEncoder,
                                             TransactionTemplate transactionTemplate) {
        return arguments -> transactionTemplate.executeWithoutResult(status -> {
            List<UserEntity> pending = userDao.findAll().stream()
                    .filter(user -> user.getPassword() != null && !PasswordHashes.isBcrypt(user.getPassword()))
                    .toList();
            pending.forEach(user -> user.setPassword(passwordEncoder.encode(user.getPassword())));
            userDao.saveAll(pending);
            if (!pending.isEmpty()) {
                log.info("Hashed {} plain-text password(s) left by an older version.", pending.size());
            }
        });
    }
}
