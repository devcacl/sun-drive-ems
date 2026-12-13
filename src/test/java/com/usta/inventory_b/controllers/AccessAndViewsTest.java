package com.usta.inventory_b.controllers;

import com.usta.inventory_b.entities.ProductEntity;
import com.usta.inventory_b.entities.SaleEntity;
import com.usta.inventory_b.entities.UserEntity;
import com.usta.inventory_b.models.daos.ProductDao;
import com.usta.inventory_b.models.daos.RoleDao;
import com.usta.inventory_b.models.daos.SaleDao;
import com.usta.inventory_b.models.dto.SaleLineRequest;
import com.usta.inventory_b.models.services.SaleService;
import com.usta.inventory_b.models.services.UserService;
import com.usta.inventory_b.security.AppUserDetailsService;
import com.usta.inventory_b.support.TestData;
import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end checks through the real security filter chain, controllers and Thymeleaf views:
 * who may open what, that every main page renders, and the sale flows from the browser's side.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AccessAndViewsTest {

    @Autowired MockMvc mvc;
    @Autowired ProductDao productDao;
    @Autowired RoleDao roleDao;
    @Autowired SaleDao saleDao;
    @Autowired UserService userService;
    @Autowired SaleService saleService;
    @Autowired AppUserDetailsService userDetailsService;

    TestData data;
    UserEntity adminUser;
    UserEntity sellerUser;
    RequestPostProcessor admin;
    RequestPostProcessor seller;

    @BeforeEach
    void setUp() {
        data = new TestData(productDao, roleDao, userService);
        adminUser = data.admin();
        sellerUser = data.seller();
        admin = loggedInAs(adminUser);
        seller = loggedInAs(sellerUser);
    }

    private RequestPostProcessor loggedInAs(UserEntity entity) {
        UserDetails principal = userDetailsService.loadUserByUsername(entity.getEmail());
        return user(principal);
    }

    // --- Authentication -------------------------------------------------------------------

    @Test
    void anonymousUsersAreSentToTheLoginPage() throws Exception {
        mvc.perform(get("/products")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/sales")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(containsString("Log in")));
        mvc.perform(get("/")).andExpect(status().isOk());
    }

    @Test
    void loginWithEmailAndPasswordSendsEachRoleToItsStartPage() throws Exception {
        mvc.perform(formLogin("/login").userParameter("email").user(adminUser.getEmail()).password(TestData.PASSWORD))
                .andExpect(authenticated().withRoles("ADMIN"))
                .andExpect(redirectedUrl("/dashboard"));
        mvc.perform(formLogin("/login").userParameter("email").user(sellerUser.getEmail().toUpperCase()).password(TestData.PASSWORD))
                .andExpect(authenticated().withRoles("VENDEDOR"))
                .andExpect(redirectedUrl("/sales"));
    }

    @Test
    void wrongPasswordsAndInactiveUsersCannotLogIn() throws Exception {
        mvc.perform(formLogin("/login").userParameter("email").user(adminUser.getEmail()).password("wrong-password"))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));

        UserEntity inactive = data.user("Seller", false);
        mvc.perform(formLogin("/login").userParameter("email").user(inactive.getEmail()).password(TestData.PASSWORD))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
    }

    // --- Role rules -----------------------------------------------------------------------

    @Test
    void sellersCannotOpenAdminPages() throws Exception {
        mvc.perform(get("/users").with(seller)).andExpect(status().isForbidden());
        mvc.perform(get("/dashboard").with(seller)).andExpect(status().isForbidden());
        mvc.perform(get("/products/new").with(seller)).andExpect(status().isForbidden());
        mvc.perform(post("/sales/cancel/1").with(seller).with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    void onlySellersRegisterSales() throws Exception {
        mvc.perform(get("/sales/new").with(admin)).andExpect(status().isForbidden());
        mvc.perform(get("/sales/new").with(seller)).andExpect(status().isOk());
    }

    @Test
    void mainPagesRenderForTheirRoles() throws Exception {
        ProductEntity car = data.product("Model 3", "100.00", 3);
        saleService.registerSale(sellerUser.getCedula(), List.of(new SaleLineRequest(car.getIdProd(), 1)));

        mvc.perform(get("/dashboard").with(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Low-stock alerts")))
                .andExpect(content().string(containsString("Model 3")));
        mvc.perform(get("/users").with(admin)).andExpect(status().isOk());
        mvc.perform(get("/users/new").with(admin)).andExpect(status().isOk());
        mvc.perform(get("/users/edit/" + sellerUser.getCedula()).with(admin)).andExpect(status().isOk());
        mvc.perform(get("/products/new").with(admin)).andExpect(status().isOk());
        mvc.perform(get("/products/edit/" + car.getIdProd()).with(admin)).andExpect(status().isOk());
        mvc.perform(get("/sales").with(admin)).andExpect(status().isOk());

        mvc.perform(get("/products").with(seller)).andExpect(status().isOk())
                .andExpect(content().string(containsString("LOW STOCK")))
                .andExpect(content().string(containsString("product(s) with low stock")));
        mvc.perform(get("/products/detail/" + car.getIdProd()).with(seller)).andExpect(status().isOk());
        mvc.perform(get("/sales").with(seller)).andExpect(status().isOk());
    }

    @Test
    void outOfStockProductsShowTheAgotadoBadge() throws Exception {
        data.product("Sold out car", "100.00", 0);
        mvc.perform(get("/products").with(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("AGOTADO")));
    }

    @Test
    void missingRecordsShowTheFriendly404Page() throws Exception {
        mvc.perform(get("/products/detail/999999").with(admin)).andExpect(status().isNotFound());
    }

    /**
     * MockMvc does not forward errors to /error like a real server does, so the error views are
     * rendered by calling /error with the attributes the server would set.
     */
    @Test
    void errorPagesRenderInTheAppStyle() throws Exception {
        mvc.perform(get("/error").accept(MediaType.TEXT_HTML).requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 403))
                .andExpect(content().string(containsString("Access denied")));
        mvc.perform(get("/error").accept(MediaType.TEXT_HTML).requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 404))
                .andExpect(content().string(containsString("Page not found")));
        mvc.perform(get("/error").accept(MediaType.TEXT_HTML).requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 500))
                .andExpect(content().string(containsString("Something went wrong")));
        mvc.perform(get("/error").accept(MediaType.TEXT_HTML).requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 405))
                .andExpect(content().string(containsString("Request could not be completed")));
    }

    // --- Sale flows -----------------------------------------------------------------------

    @Test
    void aSellerRegistersAMultiProductSaleUnderTheirOwnAccount() throws Exception {
        ProductEntity car = data.product("Model 3", "100.00", 5);
        ProductEntity panel = data.product("Panel X", "10.00", 5);

        mvc.perform(post("/sales/new").with(seller).with(csrf())
                        .param("lines[0].productId", car.getIdProd().toString())
                        .param("lines[0].quantity", "2")
                        .param("lines[1].productId", panel.getIdProd().toString())
                        .param("lines[1].quantity", "4")
                        // An attempt to pick another user as seller is ignored.
                        .param("cedula", adminUser.getCedula().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/sales/detail/*"));

        SaleEntity sale = saleDao.findBySellerWithSeller(sellerUser.getCedula()).get(0);
        assertThat(sale.getTotal()).isEqualByComparingTo("240.00");
        assertThat(car.getStock()).isEqualTo(3);
        assertThat(panel.getStock()).isEqualTo(1);
    }

    @Test
    void theFormExplainsWhyASaleWasRejected() throws Exception {
        ProductEntity car = data.product("Model 3", "100.00", 1);

        mvc.perform(post("/sales/new").with(seller).with(csrf())
                        .param("lines[0].productId", car.getIdProd().toString())
                        .param("lines[0].quantity", "3"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Insufficient stock for Model 3")));
        assertThat(car.getStock()).isEqualTo(1);
    }

    @Test
    void sellersOnlySeeTheirOwnSales() throws Exception {
        ProductEntity car = data.product("Model 3", "100.00", 5);
        UserEntity otherSeller = data.seller();
        SaleEntity othersSale = saleService.registerSale(otherSeller.getCedula(),
                List.of(new SaleLineRequest(car.getIdProd(), 1)));

        mvc.perform(get("/sales/detail/" + othersSale.getIdVenta()).with(seller)).andExpect(status().isForbidden());
        mvc.perform(get("/sales/detail/" + othersSale.getIdVenta()).with(loggedInAs(otherSeller))).andExpect(status().isOk());
        mvc.perform(get("/sales/detail/" + othersSale.getIdVenta()).with(admin)).andExpect(status().isOk());
    }

    @Test
    void anAdminCancelsASaleAndTheStockComesBack() throws Exception {
        ProductEntity car = data.product("Model 3", "100.00", 5);
        SaleEntity sale = saleService.registerSale(sellerUser.getCedula(),
                List.of(new SaleLineRequest(car.getIdProd(), 2)));

        mvc.perform(post("/sales/cancel/" + sale.getIdVenta()).with(admin).with(csrf()))
                .andExpect(status().is3xxRedirection());

        assertThat(saleDao.findById(sale.getIdVenta()).orElseThrow().isEstadoV()).isFalse();
        assertThat(car.getStock()).isEqualTo(5);
        mvc.perform(get("/sales/detail/" + sale.getIdVenta()).with(admin))
                .andExpect(content().string(containsString("CANCELLED")));
    }

    @Test
    void statusChangesNeedACsrfToken() throws Exception {
        ProductEntity car = data.product("Model 3", "100.00", 5);
        mvc.perform(post("/products/toggle/" + car.getIdProd()).with(admin)).andExpect(status().isForbidden());
        mvc.perform(post("/products/toggle/" + car.getIdProd()).with(admin).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(car.isActive()).isFalse();
    }

    @Test
    void anAdminDeactivatesAUserButNotThemselves() throws Exception {
        mvc.perform(post("/users/toggle/" + sellerUser.getCedula()).with(admin).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(sellerUser.isEstadoUsuario()).isFalse();

        mvc.perform(post("/users/toggle/" + adminUser.getCedula()).with(admin).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(adminUser.isEstadoUsuario()).isTrue();
    }

    @Test
    void editingAUserWithABlankPasswordKeepsTheCurrentOne() throws Exception {
        String hashBefore = sellerUser.getPassword();
        mvc.perform(post("/users/edit/" + sellerUser.getCedula()).with(admin).with(csrf())
                        .param("nombreUsuario", "Renamed")
                        .param("apellidoUsuario", "Seller")
                        .param("email", sellerUser.getEmail())
                        .param("password", "")
                        .param("rol.idRol", sellerUser.getRol().getIdRol().toString())
                        .param("estadoUsuario", "true"))
                .andExpect(status().is3xxRedirection());

        assertThat(sellerUser.getNombreUsuario()).isEqualTo("Renamed");
        assertThat(sellerUser.getPassword()).isEqualTo(hashBefore);
    }
}
