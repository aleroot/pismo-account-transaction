package me.aleroot.pismo.domain.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Transaction(
        @JsonProperty("transaction_id") Long transactionId,
        @JsonProperty("account_id") Long accountId,
        @JsonProperty("operation_type_id") Integer operationTypeId,
        @JsonProperty("amount") BigDecimal amount,
        @JsonProperty("event_date") LocalDateTime eventDate
) {
    public Transaction(Long accountId, Integer operationTypeId, BigDecimal amount) {
        this(null, accountId, operationTypeId, amount, LocalDateTime.now());
    }
}