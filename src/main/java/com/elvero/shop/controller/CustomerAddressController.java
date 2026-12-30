package com.elvero.shop.controller;

import com.elvero.shop.dto.AddressCreateRequest;
import com.elvero.shop.dto.AddressDto;
import com.elvero.shop.dto.AddressUpdateRequest;
import com.elvero.shop.dto.SelectAddressRequest;
import com.elvero.shop.security.AuthenticatedUser;
import com.elvero.shop.service.AddressService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ecommerce/customer/addresses")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerAddressController {

    private final AddressService addressService;


    // ADD ADDRESS
    @PostMapping("/add-address")
    public ResponseEntity<Map<String, Object>> addAddress(
            Authentication authentication,
            @Valid @RequestBody AddressCreateRequest request
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        Map<String, Object> result =
                addressService.addAddress(userId, request);

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("success", true);
        response.putAll(result);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


    // GET ALL ADDRESSES
    @GetMapping("/get-address")
    public ResponseEntity<Map<String, Object>> getAddresses(
            Authentication authentication
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        List<AddressDto> addresses =
                addressService.getAddresses(userId);

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("success", true);
        response.put("count", addresses.size());
        response.put("addresses", addresses);

        return ResponseEntity.ok(response);
    }


    // GET ADDRESS BY ID
    @GetMapping("/get-address/{addressId}")
    public ResponseEntity<Map<String, Object>> getAddressById(
            Authentication authentication,
            @PathVariable Long addressId
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        AddressDto address =
                addressService.getAddressById(userId, addressId);

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("success", true);
        response.put("address", address);

        return ResponseEntity.ok(response);
    }


    // UPDATE ADDRESS
    @PutMapping("/put-address/{addressId}")
    public ResponseEntity<Map<String, Object>> updateAddress(
            Authentication authentication,
            @PathVariable Long addressId,
            @Valid @RequestBody AddressUpdateRequest request
    ) {

        Long userId = getAuthenticatedUserId(authentication);
        System.out.println(
                "Delivery Location Type: "
                        + request.deliveryLocationType()
        );
        Map<String, Object> result =
                addressService.updateAddress(userId, addressId, request);

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("success", true);
        response.putAll(result);

        return ResponseEntity.ok(response);
    }


    // DELETE ADDRESS
    @DeleteMapping("/del-address/{addressId}")
    public ResponseEntity<Map<String, Object>> deleteAddress(
            Authentication authentication,
            @PathVariable Long addressId
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        Map<String, Object> result =
                addressService.deleteAddress(userId, addressId);

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("success", true);
        response.putAll(result);

        return ResponseEntity.ok(response);
    }


    /*
     * This assumes your JWT filter stores user_id as the
     * Authentication principal, represented as a String.
     */
    private Long getAuthenticatedUserId(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "User is not authenticated"
            );
        }

        Object principal = authentication.getPrincipal();

        if (principal instanceof AuthenticatedUser user) {
            return user.userId();
        }

        throw new IllegalStateException(
                "Unexpected authenticated principal: " +
                        principal.getClass().getName()
        );
    }

    @PostMapping("/select")
    public ResponseEntity<?> selectAddress(
            @Valid @RequestBody SelectAddressRequest request,
            Authentication authentication
    ) {

        Long userId = getAuthenticatedUserId(authentication);

        addressService.selectAddress(
                userId,
                request.addressId()
        );

        return ResponseEntity.ok(
                Map.of(
                        "success", true,
                        "message", "Delivery address selected successfully"
                )
        );
    }
}