package com.usta.inventory_b.models.daos;

import com.usta.inventory_b.entities.SaleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SaleDao extends JpaRepository<SaleEntity, Long> {

    @Query("""
    SELECT v FROM SaleEntity v
    JOIN FETCH v.usuario
    LEFT JOIN FETCH v.detalleVentas d
    LEFT JOIN FETCH d.producto
    WHERE v.idVenta=?1

""")
    Optional<SaleEntity> viewDetail(Long idVenta);

    /** Sales history, newest first, with the seller loaded in the same query (no N+1). */
    @Query("SELECT v FROM SaleEntity v JOIN FETCH v.usuario ORDER BY v.idVenta DESC")
    List<SaleEntity> findAllWithSeller();

    @Query("""
    SELECT v FROM SaleEntity v JOIN FETCH v.usuario u
    WHERE u.cedula = :cedula
    ORDER BY v.idVenta DESC
""")
    List<SaleEntity> findBySellerWithSeller(@Param("cedula") Long cedula);
}
