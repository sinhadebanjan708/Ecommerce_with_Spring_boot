package com.elvero.shop.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record SelectAddressRequest(

        @NotNull(message = "Address ID is required")
        @JsonProperty("address_id")
        Long addressId

) {}