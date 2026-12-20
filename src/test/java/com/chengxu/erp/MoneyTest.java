package com.chengxu.erp;

import com.chengxu.erp.common.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MoneyTest {

    @Test
    void amountCalculationIsExact() {
        BigDecimal amount = Money.amount(new BigDecimal("3"), new BigDecimal("19.99"));
        assertEquals(new BigDecimal("59.97"), amount);
        BigDecimal second = Money.amount(new BigDecimal("0.1"), new BigDecimal("0.2"));
        assertEquals(new BigDecimal("0.02"), second);
    }
}
