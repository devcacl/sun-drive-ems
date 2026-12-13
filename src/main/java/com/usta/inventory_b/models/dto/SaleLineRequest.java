package com.usta.inventory_b.models.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** One line of the sale form: which product and how many units. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SaleLineRequest {
    private Long productId;
    private Integer quantity;

    public boolean isBlank() {
        return productId == null && quantity == null;
    }
}
