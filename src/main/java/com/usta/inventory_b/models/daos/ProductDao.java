package com.usta.inventory_b.models.daos;

import com.usta.inventory_b.entities.ProductEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductDao extends JpaRepository<ProductEntity,Long> {

    /** Active products at or below the given stock, lowest stock first. */
    @Query("""
        SELECT p FROM ProductEntity p
        WHERE p.stock <= :threshold AND LOWER(p.estadoProd) <> 'inactive'
        ORDER BY p.stock ASC, p.nombreProd ASC
""")
    List<ProductEntity> findLowStock(@Param("threshold") int threshold);

    /** Products a seller can put on a sale: active and with at least one unit. */
    @Query("""
        SELECT p FROM ProductEntity p
        WHERE p.stock > 0 AND LOWER(p.estadoProd) <> 'inactive'
        ORDER BY p.nombreProd ASC
""")
    List<ProductEntity> findSellable();

    /** Locks the product row until the transaction ends, so two sales cannot sell the same unit. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM ProductEntity p WHERE p.idProd = :id")
    Optional<ProductEntity> findByIdForUpdate(@Param("id") Long id);

    List<ProductEntity> findByNombreProdContainingIgnoreCase(String nombreProd);
    List<ProductEntity> findAllByOrderByPrecioAsc();

    @Query("""
        SELECT p FROM ProductEntity p
        WHERE(:nombreProd IS NULL OR :nombreProd='' OR 
        LOWER(p.nombreProd) LIKE LOWER(CONCAT('%', :nombreProd, '%')))
        AND (:categoria IS NULL OR :categoria='' OR 
        LOWER(p.categoria) LIKE LOWER(CONCAT('%', :categoria, '%')))
        AND (:marca IS NULL OR :marca='' OR 
        LOWER(p.marca) LIKE LOWER(CONCAT('%', :marca, '%')))
        AND (:idProd IS NULL OR p.idProd = :idProd)
""")
    List<ProductEntity> filterProducts(
            @Param("nombreProd") String nombreProd,
            @Param("categoria") String categoria,
            @Param("marca") String marca,
            @Param("idProd") Long idProd

    );
}
