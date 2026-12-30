package com.elvero.shop.service;

import com.elvero.shop.dto.AddressCreateRequest;
import com.elvero.shop.dto.AddressDto;
import com.elvero.shop.dto.AddressUpdateRequest;
import com.elvero.shop.entity.Address;
import com.elvero.shop.entity.User;
import com.elvero.shop.repository.AddressRepository;
import com.elvero.shop.repository.UserRepository;
import com.elvero.shop.service.AddressService;

import jakarta.persistence.EntityNotFoundException;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;


    // ADD ADDRESS
    @Override
    @Transactional
    public Map<String, Object> addAddress(
            Long userId,
            AddressCreateRequest request
    ) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new EntityNotFoundException("User not found")
                );

        long addressCount = addressRepository.countByUser_Id(userId);

        boolean makeDefault =
                Boolean.TRUE.equals(request.isDefault()) ||
                        addressCount == 0;

        if (makeDefault) {
            addressRepository.clearDefaultAddresses(userId);
        }

        Address address = new Address();

        address.setUser(user);
        address.setFullName(request.fullName());
        address.setAddressLine1(request.addressLine1());
        address.setCity(request.city());
        address.setState(request.state());
        address.setPincode(request.pincode());

        address.setLatitude(request.latitude());
        address.setLongitude(request.longitude());
        address.setLocationAccuracy(request.locationAccuracy());
        address.setDeliveryLocationType(request.deliveryLocationType());
        address.setIsDefault(makeDefault);

        Address savedAddress = addressRepository.save(address);

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("message", "Address added successfully");
        response.put("address", AddressDto.from(savedAddress));

        return response;
    }


    // GET ALL ADDRESSES
    @Override
    @Transactional(readOnly = true)
    public List<AddressDto> getAddresses(Long userId) {

        return addressRepository
                .findAllByUser_IdOrderByIsDefaultDescCreatedAtDesc(userId)
                .stream()
                .map(AddressDto::from)
                .toList();
    }

    @Override
    @Transactional
    public void selectAddress(Long userId, Long addressId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new EntityNotFoundException("User not found")
                );

        Address address = addressRepository
                .findByIdAndUser_Id(addressId, userId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Address not found or does not belong to this user"
                        )
                );

        user.setSelectedAddress(address);

        userRepository.save(user);
    }

    // GET ADDRESS BY ID
    @Override
    @Transactional(readOnly = true)
    public AddressDto getAddressById(
            Long userId,
            Long addressId
    ) {

        Address address = addressRepository
                .findByIdAndUser_Id(addressId, userId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Address not found")
                );

        return AddressDto.from(address);
    }


    // UPDATE ADDRESS
    @Override
    @Transactional
    public Map<String, Object> updateAddress(
            Long userId,
            Long addressId,
            AddressUpdateRequest request
    ) {

        Address address = addressRepository
                .findByIdAndUserIdForUpdate(addressId, userId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Address not found")
                );

        // Update only supplied fields
        if (request.fullName() != null) {
            address.setFullName(request.fullName());
        }

        if (request.addressLine1() != null) {
            address.setAddressLine1(request.addressLine1());
        }

        if (request.city() != null) {
            address.setCity(request.city());
        }

        if (request.state() != null) {
            address.setState(request.state());
        }

        if (request.pincode() != null) {
            address.setPincode(request.pincode());
        }
        if (request.deliveryLocationType() != null
                && !request.deliveryLocationType().isBlank()) {

            address.setDeliveryLocationType(
                    request.deliveryLocationType().trim()
            );
        }
        if (request.latitude() != null) {
            address.setLatitude(request.latitude());
        }

        if (request.longitude() != null) {
            address.setLongitude(request.longitude());
        }

        if (request.locationAccuracy() != null) {
            address.setLocationAccuracy(request.locationAccuracy());
        }

        // If this address becomes default, clear other defaults first
        if (Boolean.TRUE.equals(request.isDefault())) {

            addressRepository.clearDefaultAddresses(userId);

            address.setIsDefault(true);

        } else if (Boolean.FALSE.equals(request.isDefault())) {

            address.setIsDefault(false);
        }

        Address updatedAddress = addressRepository.save(address);

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("message", "Address updated successfully");
        response.put("address", AddressDto.from(updatedAddress));

        return response;
    }


    // DELETE ADDRESS
    @Override
    @Transactional
    public Map<String, Object> deleteAddress(
            Long userId,
            Long addressId
    ) {

        Address address = addressRepository
                .findByIdAndUserIdForUpdate(addressId, userId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Address not found")
                );

        boolean wasDefault = Boolean.TRUE.equals(address.getIsDefault());

        addressRepository.delete(address);

        // If deleted address was default, select another address
        if (wasDefault) {

            addressRepository
                    .findFirstByUser_IdOrderByCreatedAtAsc(userId)
                    .ifPresent(nextAddress -> {
                        nextAddress.setIsDefault(true);
                        addressRepository.save(nextAddress);
                    });
        }

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("message", "Address deleted successfully");

        return response;
    }
}