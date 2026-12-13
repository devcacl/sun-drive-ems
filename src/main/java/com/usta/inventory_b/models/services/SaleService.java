package com.usta.inventory_b.models.services;

import com.usta.inventory_b.entities.SaleEntity;
import com.usta.inventory_b.models.dto.SaleLineRequest;

import java.util.List;

public interface SaleService {

    public List<SaleEntity> listAll();
    public List<SaleEntity> listBySeller(Long cedula);
    public SaleEntity findById(Long id);
    public SaleEntity viewDetail(Long idVenta);
    public SaleEntity registerSale(Long sellerCedula, List<SaleLineRequest> lines);
    public SaleEntity cancelSale(Long id);
}
