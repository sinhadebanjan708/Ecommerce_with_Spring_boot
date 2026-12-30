package com.elvero.shop.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

public record AddressUpdateRequest(

        @JsonProperty("full_name")
        String fullName,

        @JsonProperty("address_line1")
        String addressLine1,

        String city,

        String state,

        String pincode,

        BigDecimal latitude,

        @JsonProperty("delivery_location_type")
        String deliveryLocationType,

        BigDecimal longitude,

        @JsonProperty("location_accuracy")
        BigDecimal locationAccuracy,

        @JsonProperty("is_default")
        Boolean isDefault

) {}