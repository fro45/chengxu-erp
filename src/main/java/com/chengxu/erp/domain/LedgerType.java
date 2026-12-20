package com.chengxu.erp.domain;

public enum LedgerType {
    INBOUND("采购入库"),
    OUTBOUND("销售出库"),
    STOCKTAKE("盘点调整");

    private final String label;

    LedgerType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
