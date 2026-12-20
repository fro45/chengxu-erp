package com.chengxu.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class PurchaseOrderRequest {

    @NotNull(message = "请选择供应商")
    private Long supplierId;

    @NotNull(message = "请选择收货仓库")
    private Long warehouseId;

    private String remark;

    @Valid
    @NotEmpty(message = "请至少添加一行采购明细")
    private List<PurchaseLineRequest> lines;

    public Long getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(Long supplierId) {
        this.supplierId = supplierId;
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

    public List<PurchaseLineRequest> getLines() {
        return lines;
    }

    public void setLines(List<PurchaseLineRequest> lines) {
        this.lines = lines;
    }
}
