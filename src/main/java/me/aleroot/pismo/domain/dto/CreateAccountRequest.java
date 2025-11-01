package me.aleroot.pismo.domain.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CreateAccountRequest(
        @JsonProperty("document_number") String documentNumber
) { }