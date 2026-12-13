package com.usta.inventory_b.models.services;

import com.usta.inventory_b.entities.ProductEntity;
import com.usta.inventory_b.entities.SaleDetailEntity;
import com.usta.inventory_b.entities.SaleEntity;
import com.usta.inventory_b.entities.UserEntity;
import com.usta.inventory_b.exceptions.BusinessException;
import com.usta.inventory_b.exceptions.ResourceNotFoundException;
import com.usta.inventory_b.models.daos.ProductDao;
import com.usta.inventory_b.models.daos.SaleDao;
import com.usta.inventory_b.models.daos.UserDao;
import com.usta.inventory_b.models.dto.SaleLineRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class SaleServiceImpl implements SaleService {

    private final SaleDao saleDao;
    private final ProductDao productDao;
    private final UserDao userDao;

    public SaleServiceImpl(SaleDao saleDao, ProductDao productDao, UserDao userDao) {
        this.saleDao = saleDao;
        this.productDao = productDao;
        this.userDao = userDao;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SaleEntity> listAll() {
        return saleDao.findAllWithSeller();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SaleEntity> listBySeller(Long cedula) {
        return saleDao.findBySellerWithSeller(cedula);
    }

    @Override
    public SaleEntity findById(Long id) {
        return saleDao.findById(id).orElseThrow(() -> new ResourceNotFoundException("Sale not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public SaleEntity viewDetail(Long idVenta) {
        return saleDao.viewDetail(idVenta).orElseThrow(() -> new ResourceNotFoundException("Sale not found"));
    }

    /**
     * Registers a sale with one or more lines.
     *
     * <ol>
     *   <li>Lines for the same product are merged, so stock is checked against the real total.</li>
     *   <li>Every product is checked (exists, active, enough stock) <em>before</em> anything is
     *       changed. If one line fails, no stock is touched at all.</li>
     *   <li>Only then is the stock deducted and the total computed from the current prices.</li>
     * </ol>
     *
     * The method is one transaction, and product rows are locked while it runs, so two sellers
     * cannot sell the last unit twice.
     */
    @Override
    @Transactional
    public SaleEntity registerSale(Long sellerCedula, List<SaleLineRequest> lines) {
        UserEntity seller = userDao.findById(sellerCedula)
                .orElseThrow(() -> new BusinessException("The seller account no longer exists."));
        if (!seller.isEstadoUsuario()) {
            throw new BusinessException("Inactive users cannot register sales.");
        }

        Map<Long, Integer> quantities = mergeLines(lines);

        // Lock rows in id order: two sales touching the same products always lock in the same
        // order, which avoids deadlocks.
        Map<Long, ProductEntity> products = new HashMap<>();
        quantities.keySet().stream().sorted().forEach(productId -> {
            ProductEntity product = productDao.findByIdForUpdate(productId)
                    .orElseThrow(() -> new BusinessException("A selected product no longer exists."));
            products.put(productId, product);
        });

        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            ProductEntity product = products.get(entry.getKey());
            int requested = entry.getValue();
            if (!product.isActive()) {
                throw new BusinessException(product.getNombreProd() + " is inactive and cannot be sold.");
            }
            if (product.getStock() < requested) {
                throw new BusinessException("Insufficient stock for " + product.getNombreProd() + ": "
                        + product.getStock() + " available, " + requested + " requested.");
            }
        }

        SaleEntity sale = new SaleEntity();
        sale.setUsuario(seller);
        sale.setFecha(LocalDate.now());
        sale.setEstadoV(true);

        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            ProductEntity product = products.get(entry.getKey());
            int quantity = entry.getValue();

            SaleDetailEntity detail = new SaleDetailEntity();
            detail.setProducto(product);
            detail.setCantidad(quantity);
            detail.setPrecioUnit(product.getPrecio());
            detail.setSubtotal(product.getPrecio().multiply(BigDecimal.valueOf(quantity)));
            detail.setVenta(sale);
            sale.getDetalleVentas().add(detail);

            total = total.add(detail.getSubtotal());
            product.setStock(product.getStock() - quantity);
        }
        sale.setTotal(total);
        return saleDao.save(sale);
    }

    /**
     * "Anular": the sale stays in the history, marked as cancelled, and its units go back to
     * stock. A cancelled sale cannot be cancelled again, or the stock would be restored twice.
     */
    @Override
    @Transactional
    public SaleEntity cancelSale(Long id) {
        SaleEntity sale = saleDao.viewDetail(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found"));
        if (!sale.isEstadoV()) {
            throw new BusinessException("Sale #" + id + " is already cancelled.");
        }
        // Same lock order as registerSale (product id ascending), so a cancellation and a new
        // sale that touch the same products can never wait on each other.
        Map<Long, Integer> returned = new TreeMap<>();
        for (SaleDetailEntity detail : sale.getDetalleVentas()) {
            returned.merge(detail.getProducto().getIdProd(), detail.getCantidad(), Integer::sum);
        }
        for (Map.Entry<Long, Integer> entry : returned.entrySet()) {
            ProductEntity product = productDao.findByIdForUpdate(entry.getKey())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
            product.setStock(product.getStock() + entry.getValue());
        }
        sale.setEstadoV(false);
        return sale;
    }

    private Map<Long, Integer> mergeLines(List<SaleLineRequest> lines) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        if (lines != null) {
            for (SaleLineRequest line : lines) {
                if (line == null || line.isBlank()) {
                    continue;
                }
                if (line.getProductId() == null) {
                    throw new BusinessException("Select a product on every line.");
                }
                if (line.getQuantity() == null || line.getQuantity() < 1) {
                    throw new BusinessException("Quantity must be at least 1 on every line.");
                }
                quantities.merge(line.getProductId(), line.getQuantity(), Math::addExact);
            }
        }
        if (quantities.isEmpty()) {
            throw new BusinessException("Add at least one product to the sale.");
        }
        return quantities;
    }
}
