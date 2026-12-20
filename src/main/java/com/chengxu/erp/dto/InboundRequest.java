package com.chengxu.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class InboundRequest {

    @NotNull(message = "请选择采购单")
    private Long purchaseOrderId;

    private Long warehouseId;

    private String remark;

    @Valid
    @NotEmpty(message = "请至少填写一行收货数量")
    private List<InboundLineRequest> lines;

    public Long getPurchaseOrderId() {
        return purchaseOrderId;
    }

    public void setPurchaseOrderId(Long purchaseOrderId) {
        this.purchaseOrderId = purchaseOrderId;
    }

    public Long getWarehouseId() {
        return warehouseId;
    }

    public void setWarehouseId(Long warehouseId) {
        this.warehouseId = warehouseId;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public List<InboundLineRequest> getLines() {
        return lines;
    }

    public void setLines(List<InboundLineRequest> lines) {
        this.lines = lines;
    }
}
