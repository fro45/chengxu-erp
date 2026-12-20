package com.chengxu.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class StocktakeRequest {

    @NotNull(message = "请选择盘点仓库")
    private Long warehouseId;

    private String remark;

    @Valid
    @NotEmpty(message = "请至少录入一行实盘数量")
    private List<StocktakeLineRequest> lines;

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

    public List<StocktakeLineRequest> getLines() {
        return lines;
    }

    public void setLines(List<StocktakeLineRequest> lines) {
        this.lines = lines;
    }
}
