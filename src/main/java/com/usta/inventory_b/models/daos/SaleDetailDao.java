package com.usta.inventory_b.models.daos;

import com.usta.inventory_b.entities.ProductEntity;
import com.usta.inventory_b.entities.SaleDetailEntity;
import com.usta.inventory_b.entities.SaleEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SaleDetailDao extends JpaRepository<SaleDetailEntity, Long> {

    List<SaleDetailEntity> findByVenta_IdVenta(Long idVenta);
    List<SaleDetailEntity> findByProducto_IdProd(Long idProd);

    /** Rows of [product name, units sold] for completed sales, best sellers first. */
    @Query("""
        SELECT d.producto.nombreProd, SUM(d.cantidad)
        FROM SaleDetailEntity d
        WHERE d.venta.estadoV = true
        GROUP BY d.producto.idProd, d.producto.nombreProd
        ORDER BY SUM(d.cantidad) DESC
""")
    List<Object[]> findTopSellingProducts(Pageable pageable);

}
