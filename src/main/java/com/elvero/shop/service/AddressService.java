package com.elvero.shop.service;

import com.elvero.shop.dto.AddressCreateRequest;
import com.elvero.shop.dto.AddressDto;
import com.elvero.shop.dto.AddressUpdateRequest;

import java.util.List;
import java.util.Map;

public interface AddressService {

    Map<String, Object> addAddress(
            Long userId,
            AddressCreateRequest request
    );

    List<AddressDto> getAddresses(Long userId);

    AddressDto getAddressById(Long userId, Long addressId);

    Map<String, Object> updateAddress(
            Long userId,
            Long addressId,
            AddressUpdateRequest request
    );

    Map<String, Object> deleteAddress(
            Long userId,
            Long addressId
    );
    void selectAddress(Long userId, Long addressId);
}