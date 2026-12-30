package com.elvero.shop.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

public record AddressCreateRequest(

        @JsonProperty("full_name")
        @NotBlank(message = "Full name is required")
        String fullName,

        @JsonProperty("address_line1")
        @NotBlank(message = "Address is required")
        String addressLine1,

        @NotBlank(message = "City is required")
        String city,

        @NotBlank(message = "Delivery Location is required")
        @JsonProperty("delivery_location_type")
        String deliveryLocationType,

        String state,

        @NotBlank(message = "Pincode is required")
        String pincode,

        BigDecimal latitude,

        BigDecimal longitude,

        @JsonProperty("location_accuracy")
        BigDecimal locationAccuracy,

        @JsonProperty("is_default")
        Boolean isDefault

) {
}