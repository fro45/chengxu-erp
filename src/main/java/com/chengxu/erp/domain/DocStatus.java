package com.chengxu.erp.domain;

public enum DocStatus {
    DONE("已完成");

    private final String label;

    DocStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
