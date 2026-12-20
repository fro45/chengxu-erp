package com.chengxu.erp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class PurchaseLineRequest {

    @NotNull(message = "请选择商品")
    private Long productId;

    @NotNull(message = "请填写采购数量")
    @DecimalMin(value = "0.001", message = "采购数量必须大于 0")
    private BigDecimal qty;

    @NotNull(message = "请填写采购单价")
    @DecimalMin(value = "0", message = "采购单价不能为负数")
    private BigDecimal unitPrice;

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public BigDecimal getQty() {
        return qty;
    }

    public void setQty(BigDecimal qty) {
        this.qty = qty;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }
}
