package com.usta.inventory_b.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name="productos")
public class ProductEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_prod")
    private Long idProd;

    @NotBlank
    @Size(max = 50)
    @Column(name ="nombre_prod", length = 50, nullable = false)
    private String nombreProd;

    @NotBlank
    @Size(max = 50)
    @Column(name ="marca", length = 50, nullable = false)
    private String marca;

    @NotBlank
    @Size(max = 20)
    @Column(name ="categoria", length = 20, nullable = false)
    private String categoria;

    @NotNull
    @PositiveOrZero
    @Digits(integer=15, fraction = 2)
    @Column(name="precio", precision = 17, scale = 2, nullable = false)
    private BigDecimal precio;

    @NotNull
    @Min(0)
    @Column(name="stock", nullable = false)
    private Integer stock;

    @NotBlank
    @Size(max = 20)
    @Column(name = "estado_prod", length = 20, nullable = false)
    private String estadoProd;

    @Size(max=200)
    @Column(name ="foto_url", length = 200)
    private String fotoUrl;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @OneToMany(mappedBy = "producto", fetch = FetchType.LAZY)
    private List<SaleDetailEntity> detalles = new ArrayList<>();

    public ProductEntity(){}

    /** Products at or below this stock raise a low-stock alert (requirement: stock <= 5). */
    public static final int LOW_STOCK_THRESHOLD = 5;
    public static final String STATUS_ACTIVE = "Active";
    public static final String STATUS_INACTIVE = "Inactive";

    /**
     * Only "Inactive" turns a product off. Older rows used "Available" or "Out of Stock" as the
     * status; both still count as active, because being sold out is shown from the stock itself.
     */
    public boolean isActive() {
        return !STATUS_INACTIVE.equalsIgnoreCase(estadoProd);
    }

    /** "Agotado": no units left. */
    public boolean isOutOfStock() {
        return stock != null && stock == 0;
    }

    public boolean isLowStock() {
        return stock != null && stock <= LOW_STOCK_THRESHOLD;
    }
}
