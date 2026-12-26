
package com.elvero.shop.controller;

import com.elvero.shop.dto.CartDtos.*;
import com.elvero.shop.security.AuthenticatedUser;
import com.elvero.shop.service.CartService;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/ecommerce/customer/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    // GET CART
    @GetMapping
    public ResponseEntity<?> getCart(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestHeader(value = "X-Guest-Id", required = false)
            String guestId
    ) {

        CartResponse response;
        System.out.println("party__" + user);
        if (user != null) {
            response = cartService.getCart(user.userId());
        } else {
            System.out.println("oye papa ji" + guestId);
            response = cartService.getGuestCart(requireGuestId(guestId));
        }

        return ResponseEntity.ok(
                Map.of("success", true, "data", response)
        );
    }

    // ADD ITEM
    @PostMapping("/items")
    public ResponseEntity<?> addItem(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestHeader(value = "X-Guest-Id", required = false)
            String guestId,
            @RequestBody AddCartItemRequest request
    ) {

        CartItemMutationResponse response;
        System.out.println("ADD ITEM user=" + user
                + " guest=" + guestId);
        if (user != null) {
            response = cartService.addToCart(
                    user.userId(),
                    request
            );
        } else {
            response = cartService.addGuestToCart(
                    requireGuestId(guestId),
                    request
            );
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(
                Map.of("success", true, "data", response)
        );
    }

    // UPDATE ITEM QUANTITY
    @PutMapping("/items/{itemId}")
    public ResponseEntity<?> updateItem(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestHeader(value = "X-Guest-ID", required = false)
            String guestId,
            @PathVariable Long itemId,
            @RequestBody UpdateCartItemRequest request
    ) {

        CartItemMutationResponse response;

        if (user != null) {
            response = cartService.updateCartItem(
                    user.userId(),
                    itemId,
                    request
            );
        } else {
            response = cartService.updateGuestCartItem(
                    requireGuestId(guestId),
                    itemId,
                    request
            );
        }

        return ResponseEntity.ok(
                Map.of("success", true, "data", response)
        );
    }

    // REMOVE ITEM
    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<?> removeItem(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestHeader(value = "X-Guest-ID", required = false)
            String guestId,
            @PathVariable Long itemId
    ) {

        CartMessageResponse response;

        if (user != null) {
            response = cartService.removeCartItem(
                    user.userId(),
                    itemId
            );
        } else {
            response = cartService.removeGuestCartItem(
                    requireGuestId(guestId),
                    itemId
            );
        }

        return ResponseEntity.ok(
                Map.of("success", true, "data", response)
        );
    }


    @PostMapping("/merge")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<?> mergeGuestCart(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestHeader("X-Guest-Id") String guestId,
            @RequestParam(required = false) Long addressId
    ) {

        CartMessageResponse response =
                cartService.mergeGuestCart(
                        user.userId(),
                        guestId,
                        addressId
                );

        return ResponseEntity.ok(
                Map.of(
                        "success", true,
                        "data", response
                )
        );
    }

    // VALIDATE GUEST ID
    private String requireGuestId(String guestId) {

        if (guestId == null || guestId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Guest ID is required"
            );
        }

        return guestId.trim();
    }
}
