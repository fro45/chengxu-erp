package com.chengxu.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class OutboundRequest {

    @NotNull(message = "请选择出库仓库")
    private Long warehouseId;

    @NotBlank(message = "请填写客户名称")
    private String customerName;

    private String remark;

    @Valid
    @NotEmpty(message = "请至少添加一行出库明细")
    private List<OutboundLineRequest> lines;

    public Long getWarehouseId() {
        return warehouseId;
    }

    public void setWarehouseId(Long warehouseId) {
        this.warehouseId = warehouseId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public List<OutboundLineRequest> getLines() {
        return lines;
    }

    public void setLines(List<OutboundLineRequest> lines) {
        this.lines = lines;
    }
}
