package me.aleroot.pismo.domain.model;

import java.util.stream.Stream;

/**
 * Type of financial operation.
 */
public enum OperationType {

    PURCHASE(1, "PURCHASE", AmountType.DEBIT),
    INSTALLMENT_PURCHASE(2, "INSTALLMENT PURCHASE", AmountType.DEBIT),
    WITHDRAWAL(3, "WITHDRAWAL", AmountType.DEBIT),
    PAYMENT(4, "PAYMENT", AmountType.CREDIT);

    private final int id;
    private final String description;
    private final AmountType amountType;

    OperationType(int id, String description, AmountType amountType) {
        this.id = id;
        this.description = description;
        this.amountType = amountType;
    }

    public int getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    /**
     * @return The financial direction (DEBIT or CREDIT) of this operation.
     */
    public AmountType getAmountType() {
        return amountType;
    }

    /**
     * Finds an OperationType by its numeric ID.
     *
     * @param id The ID to search for.
     * @return The matching OperationType, or null if not found.
     */
    public static OperationType fromId(int id) {
        return Stream.of(OperationType.values())
                .filter(op -> op.id == id)
                .findFirst()
                .orElse(null);
    }
}