
package com.elvero.shop.controller;

import com.elvero.shop.dto.wishlist.WishlistDtos.*;
import com.elvero.shop.security.AuthenticatedUser;
import com.elvero.shop.service.WishlistService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/ecommerce/customer/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;

    // GET WISHLIST
    @GetMapping
    public ResponseEntity<?> getWishlist(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestHeader(value = "X-Guest-Id", required = false) String guestId) {

        WishlistResponse response;

        if (user != null) {
            response = wishlistService.getWishlist(user.userId());
        } else {
            if (guestId == null || guestId.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Guest ID is required"
                );
            }

            response = wishlistService.getGuestWishlist(guestId);
        }

        return ResponseEntity.ok(response);
    }

    // CREATE WISHLIST
    @PostMapping("/create")
    public ResponseEntity<?> createWishlist(
            @AuthenticationPrincipal AuthenticatedUser user) {

        WishlistResponse response =
                wishlistService.createWishlist(user.userId());

        return ResponseEntity.ok(response);
    }

    // ADD TO WISHLIST
    @PostMapping("/items")
    public ResponseEntity<?> addToWishlist(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestHeader(value = "X-Guest-Id", required = false) String guestId,
            @RequestBody AddWishlistItemRequest request) {

        WishlistMessageResponse response;

        if (user != null) {
            response = wishlistService.addToWishlist(
                    user.userId(),
                    request.variantId()
            );
        } else {
            if (guestId == null || guestId.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Guest ID is required"
                );
            }

            response = wishlistService.addToGuestWishlist(
                    guestId,
                    request.variantId()
            );
        }

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // REMOVE WISHLIST ITEM
    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<?> removeWishlistItem(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestHeader(value = "X-Guest-Id", required = false) String guestId,
            @PathVariable Long itemId) {

        WishlistMessageResponse response;

        if (user != null) {

            response = wishlistService.removeWishlistItem(
                    user.userId(),
                    itemId
            );

        } else {

            if (guestId == null || guestId.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Guest ID is required"
                );
            }

            response = wishlistService.removeGuestWishlistItem(
                    guestId,
                    itemId
            );
        }

        return ResponseEntity.ok(response);
    }

    // CLEAR WISHLIST
    @DeleteMapping
    public ResponseEntity<?> clearWishlist(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestHeader(value = "X-Guest-Id", required = false) String guestId) {

        WishlistMessageResponse response;

        if (user != null) {

            response = wishlistService.clearWishlist(user.userId());

        } else {

            if (guestId == null || guestId.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Guest ID is required"
                );
            }

            response = wishlistService.clearGuestWishlist(guestId);
        }

        return ResponseEntity.ok(response);
    }

    // MOVE WISHLIST ITEM TO CART
    @PostMapping("/items/{itemId}/move-to-cart")
    public ResponseEntity<?> moveToCart(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestHeader(value = "X-Guest-Id", required = false) String guestId,
            @PathVariable Long itemId) {

        WishlistMessageResponse response;

        if (user != null) {
            response = wishlistService.moveToCart(
                    user.userId(),
                    itemId
            );
        } else {
            if (guestId == null || guestId.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Guest ID is required"
                );
            }

            response = wishlistService.moveGuestItemToCart(
                    guestId,
                    itemId
            );
        }

        return ResponseEntity.ok(response);
    }
}
