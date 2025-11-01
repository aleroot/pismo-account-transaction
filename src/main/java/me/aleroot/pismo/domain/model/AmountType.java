package me.aleroot.pismo.domain.model;

import java.math.BigDecimal;

/**
 * Represents the financial direction of a transaction.
 */
public enum AmountType {

    /**
     * A debit transaction, which reduces an account's balance.
     * The normalized amount will be stored as a negative value.
     */
    DEBIT(-1),

    /**
     * A credit transaction, which increases an account's balance.
     * The normalized amount will be stored as a positive value.
     */
    CREDIT(1);

    private final BigDecimal multiplier;

    AmountType(int multiplier) {
        this.multiplier = new BigDecimal(multiplier);
    }

    /**
     * Normalizes a given amount based on the transaction type.
     * This method assumes the input amount is positive.
     *
     * @param amount The positive transaction amount.
     * @return A normalized BigDecimal (e.g., -50.00 for DEBIT, +123.45 for CREDIT).
     */
    public BigDecimal normalize(BigDecimal amount) {
        return amount.multiply(this.multiplier);
    }
}