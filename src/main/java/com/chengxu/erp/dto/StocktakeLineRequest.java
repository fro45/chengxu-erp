package com.chengxu.erp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class StocktakeLineRequest {

    @NotNull(message = "请选择盘点商品")
    private Long productId;

    @NotNull(message = "请填写实盘数量")
    @DecimalMin(value = "0", message = "实盘数量不能为负数")
    private BigDecimal actualQty;

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public BigDecimal getActualQty() {
        return actualQty;
    }

    public void setActualQty(BigDecimal actualQty) {
        this.actualQty = actualQty;
    }
}
