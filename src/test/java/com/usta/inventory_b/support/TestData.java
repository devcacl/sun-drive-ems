package com.usta.inventory_b.support;

import com.usta.inventory_b.entities.ProductEntity;
import com.usta.inventory_b.entities.RoleEntity;
import com.usta.inventory_b.entities.UserEntity;
import com.usta.inventory_b.models.daos.ProductDao;
import com.usta.inventory_b.models.daos.RoleDao;
import com.usta.inventory_b.models.services.UserService;

import java.math.BigDecimal;
import java.util.UUID;

/** Builds the rows the tests need. Every test runs in a transaction that is rolled back. */
public class TestData {

    public static final String PASSWORD = "Secret-pass-123";

    private final ProductDao productDao;
    private final RoleDao roleDao;
    private final UserService userService;

    public TestData(ProductDao productDao, RoleDao roleDao, UserService userService) {
        this.productDao = productDao;
        this.roleDao = roleDao;
        this.userService = userService;
    }

    public ProductEntity product(String name, String price, int stock) {
        ProductEntity product = new ProductEntity();
        product.setNombreProd(name);
        product.setMarca("Tesla");
        product.setCategoria("Electric cars");
        product.setPrecio(new BigDecimal(price));
        product.setStock(stock);
        product.setEstadoProd(ProductEntity.STATUS_ACTIVE);
        product.setFotoUrl("https://example.com/car.png");
        return productDao.save(product);
    }

    public UserEntity admin() {
        return user("Admin", true);
    }

    public UserEntity seller() {
        return user("Seller", true);
    }

    public UserEntity user(String roleName, boolean active) {
        RoleEntity role = roleDao.findFirstByRolIgnoreCase(roleName)
                .orElseGet(() -> roleDao.save(new RoleEntity(roleName)));
        UserEntity user = new UserEntity();
        user.setNombreUsuario(roleName);
        user.setApellidoUsuario("Tester");
        user.setEmail(roleName.toLowerCase() + "-" + UUID.randomUUID() + "@test.local");
        user.setPassword(PASSWORD);
        user.setEstadoUsuario(active);
        user.setRol(role);
        return userService.save(user);
    }
}
