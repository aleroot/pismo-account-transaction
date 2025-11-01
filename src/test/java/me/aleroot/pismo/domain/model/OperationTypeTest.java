package me.aleroot.pismo.domain.model;

import io.vertx.junit5.VertxExtension;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(VertxExtension.class)
class OperationTypeTest {

    @Test
    @DisplayName("fromId - should return correct enum for valid IDs")
    void fromIdShouldReturnCorrectEnum() {
        assertEquals(OperationType.PURCHASE, OperationType.fromId(1));
        assertEquals(OperationType.INSTALLMENT_PURCHASE, OperationType.fromId(2));
        assertEquals(OperationType.WITHDRAWAL, OperationType.fromId(3));
        assertEquals(OperationType.PAYMENT, OperationType.fromId(4));
    }

    @Test
    @DisplayName("fromId - should return null for invalid ID")
    void fromIdShouldReturnNullForInvalidId() {
        assertNull(OperationType.fromId(99));
        assertNull(OperationType.fromId(0));
        assertNull(OperationType.fromId(-1));
    }

    @Test
    @DisplayName("getId - should return correct ID")
    void getIdShouldReturnCorrectId() {
        assertEquals(1, OperationType.PURCHASE.getId());
        assertEquals(2, OperationType.INSTALLMENT_PURCHASE.getId());
        assertEquals(3, OperationType.WITHDRAWAL.getId());
        assertEquals(4, OperationType.PAYMENT.getId());
    }

    @Test
    @DisplayName("getAmountType - should return correct amount type")
    void getAmountType_shouldReturnCorrectAmountType() {
        assertEquals(AmountType.DEBIT, OperationType.PURCHASE.getAmountType());
        assertEquals(AmountType.DEBIT, OperationType.INSTALLMENT_PURCHASE.getAmountType());
        assertEquals(AmountType.DEBIT, OperationType.WITHDRAWAL.getAmountType());
        assertEquals(AmountType.CREDIT, OperationType.PAYMENT.getAmountType());
    }
}