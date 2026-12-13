package com.usta.inventory_b.models.services;

import com.usta.inventory_b.entities.ProductEntity;
import com.usta.inventory_b.entities.SaleEntity;
import com.usta.inventory_b.entities.UserEntity;
import com.usta.inventory_b.models.daos.ProductDao;
import com.usta.inventory_b.models.daos.RoleDao;
import com.usta.inventory_b.models.dto.SaleLineRequest;
import com.usta.inventory_b.support.TestData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DashboardServiceTest {

    @Autowired DashboardService dashboardService;
    @Autowired SaleService saleService;
    @Autowired ProductDao productDao;
    @Autowired RoleDao roleDao;
    @Autowired UserService userService;

    @Test
    void figuresCountOnlyCompletedSalesAndFlagLowStock() {
        TestData data = new TestData(productDao, roleDao, userService);
        UserEntity seller = data.seller();
        ProductEntity car = data.product("Model 3", "100.00", 20);
        ProductEntity panel = data.product("Panel X", "10.00", 6);

        saleService.registerSale(seller.getCedula(), List.of(new SaleLineRequest(car.getIdProd(), 2)));
        saleService.registerSale(seller.getCedula(), List.of(new SaleLineRequest(panel.getIdProd(), 3)));
        SaleEntity cancelled = saleService.registerSale(seller.getCedula(),
                List.of(new SaleLineRequest(car.getIdProd(), 5)));
        saleService.cancelSale(cancelled.getIdVenta());

        DashboardService.DashboardData result = dashboardService.load(LocalDate.now());

        assertThat(result.totalSold()).isEqualByComparingTo("230.00");
        assertThat(result.completedSales()).isEqualTo(2);
        assertThat(result.cancelledSales()).isEqualTo(1);
        // Panel X dropped to 3 units: at or below the threshold of 5.
        assertThat(result.lowStockProducts()).extracting(ProductEntity::getNombreProd).containsExactly("Panel X");

        assertThat(result.monthlySales().labels()).hasSize(12);
        assertThat(result.monthlySales().values().get(11)).isEqualByComparingTo("230.00");
        assertThat(result.monthlySales().values().subList(0, 11))
                .allSatisfy(value -> assertThat(value).isEqualByComparingTo(BigDecimal.ZERO));

        assertThat(result.topProducts().labels()).containsExactly("Panel X", "Model 3");
        assertThat(result.topProducts().values())
                .usingComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .containsExactly(BigDecimal.valueOf(3), BigDecimal.valueOf(2));
    }
}
