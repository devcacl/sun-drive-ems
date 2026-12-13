package com.usta.inventory_b.config;

import com.usta.inventory_b.entities.ProductEntity;
import com.usta.inventory_b.models.daos.ProductDao;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;

import java.math.BigDecimal;
import java.util.List;

/**
 * Sample products for the "dev" profile only, so the inventory, sale form and dashboard have
 * something to show on a fresh in-memory database. It never runs against PostgreSQL in
 * production, and it creates no users (the admin comes from ADMIN_EMAIL / ADMIN_PASSWORD).
 */
@Configuration
@Profile("dev")
public class DevSampleData {

    @Bean
    @Order(10)
    ApplicationRunner loadSampleProducts(ProductDao productDao) {
        return arguments -> {
            if (productDao.count() > 0) {
                return;
            }
            productDao.saveAll(List.of(
                    product("Model S Plaid", "Tesla", "Electric cars", "450000000", 8),
                    product("Formentor VZ5", "Cupra", "Electric cars", "210000000", 3),
                    product("911 GT3", "porsche", "Sport cars", "980000000", 0),
                    product("Tiger Neo 620W", "Jinko", "Solar panels", "150000000", 25)));
        };
    }

    private static ProductEntity product(String name, String brand, String category, String price, int stock) {
        ProductEntity product = new ProductEntity();
        product.setNombreProd(name);
        product.setMarca(brand);
        product.setCategoria(category);
        product.setPrecio(new BigDecimal(price));
        product.setStock(stock);
        product.setEstadoProd(ProductEntity.STATUS_ACTIVE);
        product.setFotoUrl("/images/notAvailable.jpg");
        return product;
    }
}
