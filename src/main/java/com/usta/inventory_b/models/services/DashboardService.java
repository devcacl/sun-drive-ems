package com.usta.inventory_b.models.services;

import com.usta.inventory_b.entities.ProductEntity;
import com.usta.inventory_b.entities.SaleEntity;
import com.usta.inventory_b.models.daos.ProductDao;
import com.usta.inventory_b.models.daos.SaleDao;
import com.usta.inventory_b.models.daos.SaleDetailDao;
import com.usta.inventory_b.models.daos.UserDao;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Figures for the admin dashboard. Totals and counts are computed by the database with
 * aggregate queries instead of loading every sale into memory. Cancelled sales are left out of
 * every figure, because they were not really sold.
 */
@Service
public class DashboardService {

    static final int MONTHS_IN_CHART = 12;
    static final int TOP_PRODUCTS = 5;
    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

    private final SaleDao saleDao;
    private final SaleDetailDao saleDetailDao;
    private final ProductDao productDao;
    private final UserDao userDao;

    public DashboardService(SaleDao saleDao, SaleDetailDao saleDetailDao, ProductDao productDao, UserDao userDao) {
        this.saleDao = saleDao;
        this.saleDetailDao = saleDetailDao;
        this.productDao = productDao;
        this.userDao = userDao;
    }

    public record ChartSeries(List<String> labels, List<BigDecimal> values) {
    }

    public record DashboardData(BigDecimal totalSold, long completedSales, long cancelledSales,
                                long productCount, long userCount, List<ProductEntity> lowStockProducts,
                                ChartSeries monthlySales, ChartSeries topProducts, List<SaleEntity> recentSales) {
    }

    @Transactional(readOnly = true)
    public DashboardData load(LocalDate today) {
        List<SaleEntity> recent = saleDao.findAllWithSeller().stream().limit(5).toList();
        return new DashboardData(
                saleDao.sumCompletedTotals(),
                saleDao.countByEstadoV(true),
                saleDao.countByEstadoV(false),
                productDao.count(),
                userDao.count(),
                productDao.findLowStock(ProductEntity.LOW_STOCK_THRESHOLD),
                monthlySales(today),
                topProducts(),
                recent);
    }

    /**
     * Totals for the last 12 months, oldest first. Months without sales are filled with zero so
     * the chart always shows the full year instead of skipping gaps.
     */
    ChartSeries monthlySales(LocalDate today) {
        YearMonth current = YearMonth.from(today);
        YearMonth first = current.minusMonths(MONTHS_IN_CHART - 1L);

        Map<YearMonth, BigDecimal> totals = new HashMap<>();
        for (Object[] row : saleDao.sumCompletedTotalsByMonth(first.atDay(1))) {
            YearMonth month = YearMonth.of(((Number) row[0]).intValue(), ((Number) row[1]).intValue());
            totals.put(month, (BigDecimal) row[2]);
        }

        List<String> labels = new ArrayList<>();
        List<BigDecimal> values = new ArrayList<>();
        for (YearMonth month = first; !month.isAfter(current); month = month.plusMonths(1)) {
            labels.add(month.format(MONTH_LABEL));
            values.add(totals.getOrDefault(month, BigDecimal.ZERO));
        }
        return new ChartSeries(labels, values);
    }

    ChartSeries topProducts() {
        List<String> labels = new ArrayList<>();
        List<BigDecimal> values = new ArrayList<>();
        for (Object[] row : saleDetailDao.findTopSellingProducts(PageRequest.of(0, TOP_PRODUCTS))) {
            labels.add((String) row[0]);
            values.add(BigDecimal.valueOf(((Number) row[1]).longValue()));
        }
        return new ChartSeries(labels, values);
    }
}
