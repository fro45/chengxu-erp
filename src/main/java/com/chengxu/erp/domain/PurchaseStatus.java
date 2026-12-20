package com.chengxu.erp.domain;

public enum PurchaseStatus {
    DRAFT("草稿"),
    SUBMITTED("已提交"),
    PARTIAL("部分入库"),
    COMPLETED("已完成"),
    CANCELLED("已取消");

    private final String label;

    PurchaseStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
