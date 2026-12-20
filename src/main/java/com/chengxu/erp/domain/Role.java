package com.chengxu.erp.domain;

public enum Role {
    ADMIN("管理员"),
    BUYER("采购员"),
    KEEPER("仓管");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
