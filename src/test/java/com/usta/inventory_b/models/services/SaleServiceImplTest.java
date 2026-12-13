package com.usta.inventory_b.models.services;

import com.usta.inventory_b.entities.ProductEntity;
import com.usta.inventory_b.entities.SaleDetailEntity;
import com.usta.inventory_b.entities.SaleEntity;
import com.usta.inventory_b.entities.UserEntity;
import com.usta.inventory_b.exceptions.BusinessException;
import com.usta.inventory_b.models.daos.ProductDao;
import com.usta.inventory_b.models.daos.RoleDao;
import com.usta.inventory_b.models.daos.SaleDao;
import com.usta.inventory_b.models.dto.SaleLineRequest;
import com.usta.inventory_b.support.TestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SaleServiceImplTest {

    @Autowired SaleService saleService;
    @Autowired SaleDao saleDao;
    @Autowired ProductDao productDao;
    @Autowired RoleDao roleDao;
    @Autowired UserService userService;

    TestData data;
    UserEntity seller;

    @BeforeEach
    void setUp() {
        data = new TestData(productDao, roleDao, userService);
        seller = data.seller();
    }

    @Test
    void registerSaleComputesSubtotalsAndTotalAndDeductsStock() {
        ProductEntity car = data.product("Model 3", "100.50", 10);
        ProductEntity panel = data.product("Panel X", "20.00", 4);

        SaleEntity sale = saleService.registerSale(seller.getCedula(), List.of(
                new SaleLineRequest(car.getIdProd(), 2),
                new SaleLineRequest(panel.getIdProd(), 3)));

        assertThat(sale.getIdVenta()).isNotNull();
        assertThat(sale.isEstadoV()).isTrue();
        assertThat(sale.getUsuario().getCedula()).isEqualTo(seller.getCedula());
        assertThat(sale.getDetalleVentas()).extracting(SaleDetailEntity::getSubtotal)
                .usingComparatorForType(BigDecimal::compareTo, BigDecimal.class)
                .containsExactly(new BigDecimal("201.00"), new BigDecimal("60.00"));
        assertThat(sale.getTotal()).isEqualByComparingTo("261.00");
        assertThat(productDao.findById(car.getIdProd()).orElseThrow().getStock()).isEqualTo(8);
        assertThat(productDao.findById(panel.getIdProd()).orElseThrow().getStock()).isEqualTo(1);
    }

    @Test
    void linesForTheSameProductAreMergedBeforeCheckingStock() {
        ProductEntity car = data.product("Model Y", "10.00", 5);

        SaleEntity sale = saleService.registerSale(seller.getCedula(), List.of(
                new SaleLineRequest(car.getIdProd(), 2),
                new SaleLineRequest(car.getIdProd(), 3)));

        assertThat(sale.getDetalleVentas()).hasSize(1);
        assertThat(sale.getDetalleVentas().get(0).getCantidad()).isEqualTo(5);
        assertThat(car.getStock()).isZero();

        ProductEntity other = data.product("Model S", "10.00", 5);
        assertThatThrownBy(() -> saleService.registerSale(seller.getCedula(), List.of(
                new SaleLineRequest(other.getIdProd(), 3),
                new SaleLineRequest(other.getIdProd(), 3))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Insufficient stock for Model S");
    }

    @Test
    void insufficientStockOnOneLineLeavesEveryProductUntouched() {
        ProductEntity enough = data.product("Roadster", "50.00", 10);
        ProductEntity scarce = data.product("Cybertruck", "80.00", 1);
        long salesBefore = saleDao.count();

        assertThatThrownBy(() -> saleService.registerSale(seller.getCedula(), List.of(
                new SaleLineRequest(enough.getIdProd(), 4),
                new SaleLineRequest(scarce.getIdProd(), 2))))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Insufficient stock for Cybertruck: 1 available, 2 requested.");

        assertThat(productDao.findById(enough.getIdProd()).orElseThrow().getStock()).isEqualTo(10);
        assertThat(productDao.findById(scarce.getIdProd()).orElseThrow().getStock()).isEqualTo(1);
        assertThat(saleDao.count()).isEqualTo(salesBefore);
    }

    @Test
    void inactiveProductsCannotBeSold() {
        ProductEntity car = data.product("Old model", "10.00", 5);
        car.setEstadoProd(ProductEntity.STATUS_INACTIVE);

        assertThatThrownBy(() -> saleService.registerSale(seller.getCedula(),
                List.of(new SaleLineRequest(car.getIdProd(), 1))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("inactive");
    }

    @Test
    void invalidLinesAreRejected() {
        ProductEntity car = data.product("Model 3", "10.00", 5);

        assertThatThrownBy(() -> saleService.registerSale(seller.getCedula(), List.of()))
                .isInstanceOf(BusinessException.class).hasMessageContaining("at least one product");
        assertThatThrownBy(() -> saleService.registerSale(seller.getCedula(),
                List.of(new SaleLineRequest(car.getIdProd(), 0))))
                .isInstanceOf(BusinessException.class).hasMessageContaining("at least 1");
        assertThatThrownBy(() -> saleService.registerSale(seller.getCedula(),
                List.of(new SaleLineRequest(null, 2))))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Select a product");
    }

    @Test
    void inactiveSellersCannotRegisterSales() {
        ProductEntity car = data.product("Model 3", "10.00", 5);
        UserEntity inactive = data.user("Seller", false);

        assertThatThrownBy(() -> saleService.registerSale(inactive.getCedula(),
                List.of(new SaleLineRequest(car.getIdProd(), 1))))
                .isInstanceOf(BusinessException.class);
        assertThat(car.getStock()).isEqualTo(5);
    }

    @Test
    void cancelSaleKeepsTheSaleMarksItCancelledAndRestoresStock() {
        ProductEntity car = data.product("Model 3", "10.00", 5);
        SaleEntity sale = saleService.registerSale(seller.getCedula(),
                List.of(new SaleLineRequest(car.getIdProd(), 3)));
        assertThat(car.getStock()).isEqualTo(2);

        saleService.cancelSale(sale.getIdVenta());

        SaleEntity stored = saleDao.findById(sale.getIdVenta()).orElseThrow();
        assertThat(stored.isEstadoV()).isFalse();
        assertThat(stored.getDetalleVentas()).hasSize(1);
        assertThat(productDao.findById(car.getIdProd()).orElseThrow().getStock()).isEqualTo(5);
    }

    @Test
    void cancellingASaleWithSeveralProductsRestoresEachStock() {
        ProductEntity car = data.product("Model 3", "10.00", 5);
        ProductEntity bike = data.product("E-bike", "4.00", 7);
        SaleEntity sale = saleService.registerSale(seller.getCedula(),
                List.of(new SaleLineRequest(bike.getIdProd(), 2), new SaleLineRequest(car.getIdProd(), 1)));

        saleService.cancelSale(sale.getIdVenta());

        assertThat(productDao.findById(car.getIdProd()).orElseThrow().getStock()).isEqualTo(5);
        assertThat(productDao.findById(bike.getIdProd()).orElseThrow().getStock()).isEqualTo(7);
    }

    @Test
    void aCancelledSaleCannotBeCancelledAgain() {
        ProductEntity car = data.product("Model 3", "10.00", 5);
        SaleEntity sale = saleService.registerSale(seller.getCedula(),
                List.of(new SaleLineRequest(car.getIdProd(), 3)));
        saleService.cancelSale(sale.getIdVenta());

        assertThatThrownBy(() -> saleService.cancelSale(sale.getIdVenta()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already cancelled");
        assertThat(car.getStock()).isEqualTo(5);
    }
}
