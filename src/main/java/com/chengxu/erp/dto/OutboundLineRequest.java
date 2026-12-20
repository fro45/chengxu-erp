package com.chengxu.erp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class OutboundLineRequest {

    @NotNull(message = "请选择商品")
    private Long productId;

    @NotNull(message = "请填写出库数量")
    @DecimalMin(value = "0.001", message = "出库数量必须大于 0")
    private BigDecimal qty;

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
}
