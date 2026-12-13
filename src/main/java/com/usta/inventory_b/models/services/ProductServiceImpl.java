package com.usta.inventory_b.models.services;

import com.usta.inventory_b.entities.ProductEntity;
import com.usta.inventory_b.exceptions.ResourceNotFoundException;
import com.usta.inventory_b.models.daos.ProductDao;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductServiceImpl implements ProductService {

    private final ProductDao productDao;

    public ProductServiceImpl(ProductDao productDao) {
        this.productDao = productDao;
    }

    @Override
    public List<ProductEntity> ListAll() {
        return  productDao.findAll();
    }

    @Override
    public ProductEntity findById(Long id) {
        return productDao.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    @Override
    public void save(ProductEntity product) {
        productDao.save(product);
    }

    @Override
    public void delete(Long id) {
        productDao.deleteById(id);
    }

    @Override
    public List<ProductEntity> searchByName(String nombre) {
        return productDao.findByNombreProdContainingIgnoreCase(nombre);
    }

    @Override
    public List<ProductEntity> filterProducts(String name, String categoria, String marca, Long idProd) {
        return productDao.filterProducts(name, categoria, marca, idProd);
    }

    @Override
    public ProductEntity toggleStatus(Long id) {
        ProductEntity product = findById(id);
        product.setEstadoProd(product.isActive() ? ProductEntity.STATUS_INACTIVE : ProductEntity.STATUS_ACTIVE);
        return productDao.save(product);
    }

    @Override
    public List<ProductEntity> findLowStock() {
        return productDao.findLowStock(ProductEntity.LOW_STOCK_THRESHOLD);
    }

    @Override
    public List<ProductEntity> findSellable() {
        return productDao.findSellable();
    }
}
