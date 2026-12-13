package com.usta.inventory_b.config;

import com.usta.inventory_b.entities.RoleEntity;
import com.usta.inventory_b.models.services.RoleService;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import java.util.List;

@Configuration
public class RoleInitializer {

    @Bean
    @Order(1)
    ApplicationRunner initializeRoles(RoleService roleService) {
        return arguments -> {
            // The requirements define two roles: ADMIN and VENDEDOR (stored as "Seller").
            List<String> requiredRoles = List.of("Admin", "Seller");
            List<String> currentRoles = roleService.listAll().stream()
                    .map(RoleEntity::getRol)
                    .map(String::toLowerCase)
                    .toList();
            for (String role : requiredRoles) {
                if (!currentRoles.contains(role.toLowerCase())) {
                    roleService.save(new RoleEntity(role));
                }
            }
        };
    }
}
