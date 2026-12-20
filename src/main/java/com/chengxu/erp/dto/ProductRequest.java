package com.chengxu.erp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class ProductRequest {

    @NotBlank(message = "请填写商品编码")
    private String code;

    @NotBlank(message = "请填写商品名称")
    private String name;

    private String spec;

    @NotBlank(message = "请填写计量单位")
    private String unit;

    @NotNull(message = "请填写进价")
    @DecimalMin(value = "0", message = "进价不能为负数")
    private BigDecimal purchasePrice;

    @NotNull(message = "请填写售价")
    @DecimalMin(value = "0", message = "售价不能为负数")
    private BigDecimal salePrice;

    @NotNull(message = "请填写安全库存")
    @DecimalMin(value = "0", message = "安全库存不能为负数")
    private BigDecimal safetyStock;

    private Boolean enabled;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSpec() {
        return spec;
    }

    public void setSpec(String spec) {
        this.spec = spec;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public BigDecimal getPurchasePrice() {
        return purchasePrice;
    }

    public void setPurchasePrice(BigDecimal purchasePrice) {
        this.purchasePrice = purchasePrice;
    }

    public BigDecimal getSalePrice() {
        return salePrice;
    }

    public void setSalePrice(BigDecimal salePrice) {
        this.salePrice = salePrice;
    }

    public BigDecimal getSafetyStock() {
        return safetyStock;
    }

    public void setSafetyStock(BigDecimal safetyStock) {
        this.safetyStock = safetyStock;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
