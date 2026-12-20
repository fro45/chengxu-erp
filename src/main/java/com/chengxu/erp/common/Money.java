package com.chengxu.erp.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Money {

    public static final int QTY_SCALE = 3;
    public static final int PRICE_SCALE = 4;
    public static final int AMOUNT_SCALE = 2;

    private Money() {
    }

    public static BigDecimal qty(BigDecimal value) {
        if (value == null) {
            throw ApiException.badRequest("数量不能为空");
        }
        return value.setScale(QTY_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal price(BigDecimal value) {
        if (value == null) {
            throw ApiException.badRequest("单价不能为空");
        }
        return value.setScale(PRICE_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal amount(BigDecimal qty, BigDecimal unitPrice) {
        return qty(qty).multiply(price(unitPrice)).setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal amount(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
        }
        return value.setScale(AMOUNT_SCALE, RoundingMode.HALF_UP);
    }

    public static void requirePositiveQty(BigDecimal qty, String field) {
        if (qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.badRequest(field + "必须大于 0");
        }
    }

    public static void requireNonNegative(BigDecimal value, String field) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
            throw ApiException.badRequest(field + "不能为负数");
        }
    }
}
