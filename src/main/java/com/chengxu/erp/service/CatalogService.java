package com.chengxu.erp.service;

import com.chengxu.erp.common.ApiException;
import com.chengxu.erp.common.Money;
import com.chengxu.erp.domain.Product;
import com.chengxu.erp.domain.Role;
import com.chengxu.erp.domain.Supplier;
import com.chengxu.erp.domain.Warehouse;
import com.chengxu.erp.dto.ProductRequest;
import com.chengxu.erp.dto.SupplierRequest;
import com.chengxu.erp.repo.ProductRepository;
import com.chengxu.erp.repo.SupplierRepository;
import com.chengxu.erp.repo.WarehouseRepository;
import com.chengxu.erp.security.Auths;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CatalogService {

    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final WarehouseRepository warehouseRepository;

    public CatalogService(ProductRepository productRepository,
                          SupplierRepository supplierRepository,
                          WarehouseRepository warehouseRepository) {
        this.productRepository = productRepository;
        this.supplierRepository = supplierRepository;
        this.warehouseRepository = warehouseRepository;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listProducts(String keyword) {
        return productRepository.search(keyword).stream().map(this::toProduct).toList();
    }

    @Transactional
    public Map<String, Object> saveProduct(Long id, ProductRequest request) {
        Auths.requireAny(Role.ADMIN);
        String code = request.getCode().trim();
        Product product = id == null ? new Product() : productRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("商品不存在"));
        productRepository.findByCode(code).ifPresent(existing -> {
            if (id == null || !existing.getId().equals(id)) {
                throw ApiException.badRequest("商品编码已存在");
            }
        });
        product.setCode(code);
        product.setName(request.getName().trim());
        product.setSpec(trimToNull(request.getSpec()));
        product.setUnit(request.getUnit().trim());
        product.setPurchasePrice(Money.price(request.getPurchasePrice()));
        product.setSalePrice(Money.price(request.getSalePrice()));
        product.setSafetyStock(Money.qty(request.getSafetyStock()));
        product.setEnabled(request.getEnabled() == null || request.getEnabled());
        return toProduct(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listSuppliers(String keyword) {
        Auths.requireAny(Role.BUYER, Role.KEEPER);
        return supplierRepository.search(keyword).stream().map(this::toSupplier).toList();
    }

    @Transactional
    public Map<String, Object> saveSupplier(Long id, SupplierRequest request) {
        Auths.requireAny(Role.BUYER);
        String code = request.getCode().trim();
        Supplier supplier = id == null ? new Supplier() : supplierRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("供应商不存在"));
        supplierRepository.findByCode(code).ifPresent(existing -> {
            if (id == null || !existing.getId().equals(id)) {
                throw ApiException.badRequest("供应商编码已存在");
            }
        });
        supplier.setCode(code);
        supplier.setName(request.getName().trim());
        supplier.setContact(trimToNull(request.getContact()));
        supplier.setPhone(trimToNull(request.getPhone()));
        supplier.setAddress(trimToNull(request.getAddress()));
        supplier.setRemark(trimToNull(request.getRemark()));
        supplier.setEnabled(request.getEnabled() == null || request.getEnabled());
        return toSupplier(supplierRepository.save(supplier));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listWarehouses() {
        return warehouseRepository.findAllByOrderByIdAsc().stream().map(this::toWarehouse).toList();
    }

    public Map<String, Object> toProduct(Product product) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", product.getId());
        map.put("code", product.getCode());
        map.put("name", product.getName());
        map.put("spec", product.getSpec());
        map.put("unit", product.getUnit());
        map.put("purchasePrice", product.getPurchasePrice());
        map.put("salePrice", product.getSalePrice());
        map.put("safetyStock", product.getSafetyStock());
        map.put("enabled", product.isEnabled());
        return map;
    }

    public Map<String, Object> toSupplier(Supplier supplier) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", supplier.getId());
        map.put("code", supplier.getCode());
        map.put("name", supplier.getName());
        map.put("contact", supplier.getContact());
        map.put("phone", supplier.getPhone());
        map.put("address", supplier.getAddress());
        map.put("remark", supplier.getRemark());
        map.put("enabled", supplier.isEnabled());
        return map;
    }

    public Map<String, Object> toWarehouse(Warehouse warehouse) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", warehouse.getId());
        map.put("code", warehouse.getCode());
        map.put("name", warehouse.getName());
        map.put("address", warehouse.getAddress());
        map.put("enabled", warehouse.isEnabled());
        return map;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
