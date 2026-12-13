package com.usta.inventory_b.config;

import com.usta.inventory_b.entities.RoleEntity;
import com.usta.inventory_b.entities.UserEntity;
import com.usta.inventory_b.models.daos.RoleDao;
import com.usta.inventory_b.models.daos.UserDao;
import com.usta.inventory_b.models.services.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

/**
 * Creates the first administrator on an empty database, so somebody can log in and create the
 * other users. The credentials come from the ADMIN_EMAIL and ADMIN_PASSWORD environment
 * variables; nothing is hard-coded, and nothing happens once any user exists.
 */
@Configuration
public class AdminInitializer {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    @Bean
    @Order(3)
    ApplicationRunner createDefaultAdmin(UserDao userDao, RoleDao roleDao, UserService userService,
                                         @Value("${ADMIN_EMAIL:}") String adminEmail,
                                         @Value("${ADMIN_PASSWORD:}") String adminPassword) {
        return arguments -> {
            if (userDao.count() > 0) {
                return;
            }
            if (adminEmail.isBlank() || adminPassword.isBlank()) {
                log.warn("No users exist and ADMIN_EMAIL / ADMIN_PASSWORD are not set: "
                        + "no administrator was created, so nobody can log in yet.");
                return;
            }
            RoleEntity adminRole = roleDao.findFirstByRolIgnoreCase("Admin")
                    .orElseGet(() -> roleDao.save(new RoleEntity("Admin")));

            UserEntity admin = new UserEntity();
            admin.setNombreUsuario("System");
            admin.setApellidoUsuario("Administrator");
            admin.setEmail(adminEmail);
            admin.setPassword(adminPassword);
            admin.setEstadoUsuario(true);
            admin.setRol(adminRole);
            userService.save(admin);
            log.info("Created the default administrator account from ADMIN_EMAIL.");
        };
    }
}
