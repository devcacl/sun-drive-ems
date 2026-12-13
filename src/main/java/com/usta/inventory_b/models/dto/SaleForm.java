package com.usta.inventory_b.models.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * What the "register sale" form posts. The seller is not part of it on purpose: it is always
 * the logged-in user, so nobody can register a sale in someone else's name.
 */
@Data
public class SaleForm {
    private List<SaleLineRequest> lines = new ArrayList<>();
}
