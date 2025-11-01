package me.aleroot.pismo.domain.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record Account(
        @JsonProperty("account_id") Long accountId,
        @JsonProperty("document_number") String documentNumber
) { }