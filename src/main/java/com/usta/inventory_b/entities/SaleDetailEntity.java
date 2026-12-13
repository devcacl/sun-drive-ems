package com.usta.inventory_b.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import lombok.ToString;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@Entity
@Table(name = "detalles_ventas")

public class SaleDetailEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_detalle")
    private Long idDetalle;

    @NotNull
    @Min(1)
    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;

    @NotNull
    @PositiveOrZero
    @Digits(integer=15, fraction = 2)
    @Column(name="precio_unit", precision = 17, scale = 2, nullable = false)
    private BigDecimal precioUnit;

    @NotNull
    @PositiveOrZero
    @Digits(integer=17, fraction = 2)
    @Column(name="subtotal", precision = 19, scale = 2, nullable = false)
    private BigDecimal subtotal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_prod", nullable = false)
    private ProductEntity producto;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name="id_venta", nullable = false)
    private SaleEntity venta;

    public SaleDetailEntity (){}
}






