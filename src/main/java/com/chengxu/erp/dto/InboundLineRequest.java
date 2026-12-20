package com.chengxu.erp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class InboundLineRequest {

    @NotNull(message = "请指定采购明细")
    private Long purchaseOrderLineId;

    @NotNull(message = "请填写收货数量")
    @DecimalMin(value = "0.001", message = "收货数量必须大于 0")
    private BigDecimal qty;

    public Long getPurchaseOrderLineId() {
        return purchaseOrderLineId;
    }

    public void setPurchaseOrderLineId(Long purchaseOrderLineId) {
        this.purchaseOrderLineId = purchaseOrderLineId;
    }

    public BigDecimal getQty() {
        return qty;
    }

    public void setQty(BigDecimal qty) {
        this.qty = qty;
    }
}
