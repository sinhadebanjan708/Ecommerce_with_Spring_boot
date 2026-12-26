
package com.elvero.shop.service;

import com.elvero.shop.dto.CartDtos.*;
import com.elvero.shop.entity.*;
import com.elvero.shop.repository.*;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductVariantRepository variantRepository;
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final AddressRepository addressRepository;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductVariantRepository variantRepository,
            InventoryRepository inventoryRepository,
            UserRepository userRepository,
            AddressRepository addressRepository
    ) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.variantRepository = variantRepository;
        this.inventoryRepository = inventoryRepository;
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
    }

    // --------------------------------------------------
    // GET OR CREATE ACTIVE CART
    // --------------------------------------------------
//private Cart getOrCreateCart(Long userId) {
//
//    Address defaultAddress = addressRepository
//            .findFirstByUser_IdAndIsDefaultTrue(userId)
//            .orElseThrow(() -> new ResponseStatusException(
//                    HttpStatus.BAD_REQUEST,
//                    "Please select a default delivery address"
//            ));
//
//    return cartRepository
//            .findFirstByUser_IdAndStatusOrderByIdDesc(
//                    userId, "active"
//            )
//            .map(cart -> {
//                cart.setSelectedAddress(defaultAddress);
//                return cartRepository.save(cart);
//            })
//            .orElseGet(() -> {
//
//                Cart cart = new Cart();
//                cart.setUser(userRepository.getReferenceById(userId));
//                cart.setStatus("active");
//                cart.setSelectedAddress(defaultAddress);
//
//                return cartRepository.save(cart);
//            });
//}

    private Cart getOrCreateCart(Long userId) {

        return cartRepository
                .findFirstByUser_IdAndStatusOrderByIdDesc(
                        userId,
                        "active"
                )
                .orElseGet(() -> {

                    Cart cart = new Cart();

                    cart.setUser(
                            userRepository.getReferenceById(userId)
                    );

                    cart.setGuestId(null);
                    cart.setSelectedAddress(null);
                    cart.setStatus("active");

                    return cartRepository.save(cart);
                });
    }
    // --------------------------------------------------
    // GET CART
    // --------------------------------------------------

    @Transactional
    public CartResponse getCart(Long userId) {

        Cart cart = getOrCreateCart(userId);

        List<CartItem> cartItems =
                cartItemRepository.findCartItemsWithDetails(cart.getId());

        BigDecimal subtotal = BigDecimal.ZERO;
        int totalQuantity = 0;

        List<CartItemResponse> items = new java.util.ArrayList<>();

        for (CartItem item : cartItems) {

            ProductVariant variant = item.getVariant();
            Product product = variant.getProduct();

            BigDecimal price = getSelectedPrice(variant);

            BigDecimal itemTotal = price.multiply(
                    BigDecimal.valueOf(item.getQuantity())
            );

            subtotal = subtotal.add(itemTotal);
            totalQuantity += item.getQuantity();

            items.add(toCartItemResponse(item, price, itemTotal));
        }

        return new CartResponse(
                cart.getId(),
                cart.getStatus(),
                items.size(),
                totalQuantity,
                subtotal,
                items
        );
    }

    // --------------------------------------------------
    // ADD TO CART
    // --------------------------------------------------


    @Transactional
    public CartItemMutationResponse addToCart(
            Long userId,
            AddCartItemRequest request
    ) {

        if (request.variantId() == null ||
                request.variantId() <= 0) {
            throw new IllegalArgumentException(
                    "Valid variant ID is required"
            );
        }

        int quantity = request.quantity() == null
                ? 1
                : request.quantity();

        if (quantity < 1) {
            throw new IllegalArgumentException(
                    "Quantity must be a positive integer"
            );
        }

        // Validate variant and product
        ProductVariant variant = variantRepository
                .findByIdAndStatusAndProduct_Status(
                        request.variantId(),
                        "ACTIVE",
                        "PUBLISHED"
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "Product variant not available"
                ));

        // Lock active cart while modifying it
//        Cart cart = cartRepository
//                .findActiveCartForUpdate(userId)
//                .orElseGet(() -> {
//
//                    Address defaultAddress = addressRepository
//                            .findFirstByUser_IdAndIsDefaultTrue(userId)
//                            .orElseThrow(() -> new ResponseStatusException(
//                                    HttpStatus.BAD_REQUEST,
//                                    "Please select a default delivery address"
//                            ));
//
//                    Cart newCart = new Cart();
//                    newCart.setUser(userRepository.getReferenceById(userId));
//                    newCart.setStatus("active");
//
//                    // Pass Address entity, not AddressRepository
//                    newCart.setSelectedAddress(defaultAddress);
//
//                    return cartRepository.save(newCart);
//                });

        // Ensure existing cart also has a selected address
//        if (cart.getSelectedAddress() == null) {
//            Cart newCart = new Cart();
//            Address defaultAddress = addressRepository
//                    .findFirstByUser_IdAndIsDefaultTrue(userId)
//                    .orElseThrow(() -> new ResponseStatusException(
//                            HttpStatus.BAD_REQUEST,
//                            "Please select a default delivery address"
//                    ));
//
//            newCart.setSelectedAddress(defaultAddress);
//            cartRepository.save(cart);
//        }

        Cart cart = cartRepository
                .findActiveCartForUpdate(userId)
                .orElseGet(() -> {

                    Cart newCart = new Cart();

                    newCart.setUser(
                            userRepository.getReferenceById(userId)
                    );

                    newCart.setGuestId(null);
                    newCart.setStatus("active");

                    return cartRepository.save(newCart);
                });

        // Check whether this variant already exists
        CartItem cartItem = cartItemRepository
                .findByCart_IdAndVariant_Id(
                        cart.getId(),
                        variant.getId()
                )
                .orElse(null);

        int finalQuantity =
                (cartItem == null ? 0 : cartItem.getQuantity())
                        + quantity;

        // Validate stock for inventory products
        validateStock(variant, finalQuantity);

        if (cartItem != null) {

            cartItem.setQuantity(finalQuantity);

        } else {

            cartItem = new CartItem();
            cartItem.setCart(cart);
            cartItem.setVariant(variant);
            cartItem.setQuantity(quantity);
            cartItem.setSize(variant.getSize());
        }

        cartItemRepository.save(cartItem);

        return new CartItemMutationResponse(
                "Product added to cart successfully",
                cart.getId(),
                toCartItemResponse(
                        cartItem,
                        getSelectedPrice(variant),
                        getSelectedPrice(variant)
                                .multiply(BigDecimal.valueOf(cartItem.getQuantity()))
                )
        );
    }

    private Cart getOrCreateGuestCart(String guestId) {

        if (guestId == null || guestId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Guest ID is required"
            );
        }

        return cartRepository
                .findFirstByGuestIdAndStatusOrderByIdDesc(
                        guestId,
                        "active"
                )
                .orElseGet(() -> {

                    Cart cart = new Cart();

                    cart.setUser(null);
                    cart.setGuestId(guestId);
                    cart.setSelectedAddress(null);
                    cart.setStatus("active");

                    return cartRepository.save(cart);
                });
    }


    // --------------------------------------------------
    // UPDATE CART ITEM
    // --------------------------------------------------
    @Transactional
    public CartResponse getGuestCart(String guestId) {

        Cart cart = getOrCreateGuestCart(guestId);

        List<CartItem> cartItems =
                cartItemRepository.findCartItemsWithDetails(
                        cart.getId()
                );

        BigDecimal subtotal = BigDecimal.ZERO;
        int totalQuantity = 0;

        List<CartItemResponse> items = new java.util.ArrayList<>();

        for (CartItem item : cartItems) {

            ProductVariant variant = item.getVariant();

            BigDecimal price = getSelectedPrice(variant);

            BigDecimal itemTotal = price.multiply(
                    BigDecimal.valueOf(item.getQuantity())
            );

            subtotal = subtotal.add(itemTotal);
            totalQuantity += item.getQuantity();

            items.add(
                    toCartItemResponse(item, price, itemTotal)
            );
        }

        return new CartResponse(
                cart.getId(),
                cart.getStatus(),
                items.size(),
                totalQuantity,
                subtotal,
                items
        );
    }


    @Transactional
    public CartItemMutationResponse addGuestToCart(
            String guestId,
            AddCartItemRequest request
    ) {

        if (request.variantId() == null ||
                request.variantId() <= 0) {

            throw new IllegalArgumentException(
                    "Valid variant ID is required"
            );
        }

        int quantity = request.quantity() == null
                ? 1
                : request.quantity();

        if (quantity < 1) {
            throw new IllegalArgumentException(
                    "Quantity must be a positive integer"
            );
        }

        ProductVariant variant = variantRepository
                .findByIdAndStatusAndProduct_Status(
                        request.variantId(),
                        "ACTIVE",
                        "PUBLISHED"
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "Product variant not available"
                ));

        Cart cart = getOrCreateGuestCart(guestId);

        CartItem cartItem = cartItemRepository
                .findByCart_IdAndVariant_Id(
                        cart.getId(),
                        variant.getId()
                )
                .orElse(null);

        int finalQuantity =
                (cartItem == null ? 0 : cartItem.getQuantity())
                        + quantity;

        validateStock(variant, finalQuantity);

        if (cartItem != null) {

            cartItem.setQuantity(finalQuantity);

        } else {

            cartItem = new CartItem();

            cartItem.setCart(cart);
            cartItem.setVariant(variant);
            cartItem.setQuantity(quantity);
            cartItem.setSize(variant.getSize());
        }

        cartItemRepository.save(cartItem);

        BigDecimal price = getSelectedPrice(variant);

        return new CartItemMutationResponse(
                "Product added to guest cart successfully",
                cart.getId(),
                toCartItemResponse(
                        cartItem,
                        price,
                        price.multiply(
                                BigDecimal.valueOf(cartItem.getQuantity())
                        )
                )
        );
    }

    @Transactional
    public CartItemMutationResponse updateGuestCartItem(
            String guestId,
            Long itemId,
            UpdateCartItemRequest request
    ) {

        if (request.quantity() == null ||
                request.quantity() < 1) {

            throw new IllegalArgumentException(
                    "Invalid quantity"
            );
        }

        Cart cart = cartRepository
                .findActiveGuestCartForUpdate(guestId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Guest cart not found"
                ));

        CartItem item = cartItemRepository
                .findCartItemForUpdate(itemId, cart.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cart item not found"
                ));

        ProductVariant variant = item.getVariant();

        if (variant == null ||
                !"ACTIVE".equalsIgnoreCase(variant.getStatus())) {

            throw new IllegalArgumentException(
                    "Product variant is unavailable"
            );
        }

        validateStock(variant, request.quantity());

        item.setQuantity(request.quantity());

        if (request.size() != null &&
                !request.size().isBlank()) {
            item.setSize(request.size());
        }

        cartItemRepository.save(item);

        BigDecimal price = getSelectedPrice(variant);

        BigDecimal itemTotal = price.multiply(
                BigDecimal.valueOf(item.getQuantity())
        );

        return new CartItemMutationResponse(
                "Guest cart quantity updated successfully",
                cart.getId(),
                toCartItemResponse(item, price, itemTotal)
        );
    }

    @Transactional
    public CartMessageResponse removeGuestCartItem(
            String guestId,
            Long itemId
    ) {

        Cart cart = cartRepository
                .findActiveGuestCartForUpdate(guestId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Guest cart not found"
                ));

        CartItem item = cartItemRepository
                .findCartItemForUpdate(itemId, cart.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cart item not found"
                ));

        cartItemRepository.delete(item);

        return new CartMessageResponse(
                "Guest cart item removed successfully"
        );
    }
    @Transactional
    public CartItemMutationResponse updateCartItem(
            Long userId,
            Long itemId,
            UpdateCartItemRequest request
    ) {

        if (request.quantity() == null ||
                request.quantity() < 1) {
            throw new IllegalArgumentException(
                    "Invalid quantity"
            );
        }

        Cart cart = cartRepository
                .findActiveCartForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cart not found"
                ));

        CartItem item = cartItemRepository
                .findCartItemForUpdate(itemId, cart.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cart item not found"
                ));

        ProductVariant variant = item.getVariant();

        if (variant == null ||
                !"ACTIVE".equalsIgnoreCase(variant.getStatus())) {
            throw new IllegalArgumentException(
                    "Product variant is unavailable"
            );
        }

        validateStock(variant, request.quantity());

        item.setQuantity(request.quantity());

        // Keep the size update supported by your existing API.
        // If size is determined entirely by the variant, use variant.getSize()
        // instead of accepting an independently supplied size.
        if (request.size() != null &&
                !request.size().isBlank()) {
            item.setSize(request.size());
        }

        cartItemRepository.save(item);

        BigDecimal price = getSelectedPrice(variant);
        BigDecimal itemTotal = price.multiply(
                BigDecimal.valueOf(item.getQuantity())
        );

        return new CartItemMutationResponse(
                "Cart quantity updated successfully",
                cart.getId(),
                toCartItemResponse(item, price, itemTotal)
        );
    }

    // --------------------------------------------------
    // REMOVE CART ITEM
    // --------------------------------------------------

    @Transactional
    public CartMessageResponse removeCartItem(
            Long userId,
            Long itemId
    ) {

        Cart cart = cartRepository
                .findActiveCartForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cart not found"
                ));

        CartItem item = cartItemRepository
                .findCartItemForUpdate(itemId, cart.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cart item not found"
                ));

        cartItemRepository.delete(item);

        return new CartMessageResponse(
                "Cart item removed successfully"
        );
    }

    // --------------------------------------------------
    // CLEAR CART
    // --------------------------------------------------

    @Transactional
    public CartMessageResponse clearCart(Long userId) {

        Cart cart = cartRepository
                .findActiveCartForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Cart not found"
                ));

        cartItemRepository.deleteAllByCart_Id(cart.getId());

        return new CartMessageResponse(
                "Cart cleared successfully"
        );
    }


//    @Transactional
//    public CartMessageResponse mergeGuestCart(
//            Long userId,
//            String guestId
//    ) {
//
//        if (userId == null) {
//            throw new ResponseStatusException(
//                    HttpStatus.UNAUTHORIZED,
//                    "Customer authentication is required"
//            );
//        }
//        System.out.println("merge userId={}" + userId);
//        if (guestId == null || guestId.isBlank()) {
//            throw new ResponseStatusException(
//                    HttpStatus.BAD_REQUEST,
//                    "Guest ID is required"
//            );
//        }
//
//        Cart guestCart = cartRepository
//                .findActiveGuestCartForUpdate(guestId)
//                .orElse(null);
//
//        if (guestCart == null) {
//            return new CartMessageResponse(
//                    "No active guest cart found"
//            );
//        }
//
//        Cart customerCart = cartRepository
//                .findActiveCartForUpdate(userId)
//                .orElse(null);
//
//
//        // New customer with no cart: adopt the guest cart row.
//        if (customerCart == null) {
//            guestCart.setUser(userRepository.getReferenceById(userId));     // use your entity's setter, e.g. setUser(...)
//            guestCart.setGuestId(null);      // stop it being found as a guest cart
//            cartRepository.save(guestCart);
//
//            return new CartMessageResponse("Guest cart merged successfully");
//        }
//
//        List<CartItem> guestItems =
//                cartItemRepository.findAllByCart_Id(
//                        guestCart.getId()
//                );
//
//        for (CartItem guestItem : guestItems) {
//            ProductVariant variant = guestItem.getVariant();
//
//            if (variant == null || variant.getProduct() == null
//                    || !"ACTIVE".equalsIgnoreCase(variant.getStatus())
//                    || !"PUBLISHED".equalsIgnoreCase(variant.getProduct().getStatus())) {
//                cartItemRepository.delete(guestItem);   // drop it, keep merging
//                continue;
//            }
//
//            CartItem customerItem = cartItemRepository
//                    .findByCartAndVariantForUpdate(customerCart.getId(), variant.getId())
//                    .orElse(null);
//
//            int customerQuantity = customerItem == null ? 0 : customerItem.getQuantity();
//            int finalQuantity = Math.addExact(customerQuantity, guestItem.getQuantity());
//
//            try {
//                validateStock(variant, finalQuantity);
//            } catch (ResponseStatusException e) {
//                cartItemRepository.delete(guestItem);   // not enough stock: keep existing quantity
//                continue;
//            }
//
//            if (customerItem != null) {
//                customerItem.setQuantity(finalQuantity);
//                cartItemRepository.save(customerItem);
//                cartItemRepository.delete(guestItem);
//            } else {
//                guestItem.setCart(customerCart);
//                cartItemRepository.save(guestItem);
//            }
//        }
//        guestCart.setStatus("merged");
//
//        cartRepository.save(guestCart);
//
//        return new CartMessageResponse(
//                "Guest cart merged successfully"
//        );
//    }

    // --------------------------------------------------
    // STOCK VALIDATION
    // --------------------------------------------------
//    @Transactional
//    public CartMessageResponse mergeGuestCart(
//            Long userId,
//            String guestId,
//            Long addressId
//    ) {
//        if (userId == null) {
//            throw new ResponseStatusException(
//                    HttpStatus.UNAUTHORIZED,
//                    "Customer authentication is required"
//            );
//        }
//
//        if (guestId == null || guestId.isBlank()) {
//            throw new ResponseStatusException(
//                    HttpStatus.BAD_REQUEST,
//                    "Guest ID is required"
//            );
//        }
//
//        // Find the EXISTING guest cart using X-Guest-Id.
//        Cart guestCart = cartRepository
//                .findActiveGuestCartForUpdate(guestId)
//                .orElseThrow(() -> new ResponseStatusException(
//                        HttpStatus.NOT_FOUND,
//                        "No active guest cart found"
//                ));
//
//        // Find an existing customer cart.
//        Cart customerCart = cartRepository
//                .findActiveCartForUpdate(userId)
//                .orElse(null);
//
//        // If the customer has no cart, reuse the guest cart row.
//        if (customerCart == null) {
//
//            guestCart.setUser(userRepository.getReferenceById(userId));
//            guestCart.setGuestId(null);
//
//            if (addressId != null) {
//                guestCart.setSelectedAddress(
//                        addressRepository.getReferenceById(addressId)
//                );
//            }
//
//            // No new Cart object is created.
//            // Hibernate updates the existing managed entity.
//            cartRepository.save(guestCart);
//
//            System.out.println("Incoming guestId: " + guestId);
//            System.out.println("Found guestCartId: " + guestCart.getId());
//            System.out.println("Found guestCartGuestId: " + guestCart.getGuestId());
//            System.out.println("Found guestCartUserId: " +
//                    (guestCart.getUser() != null
//                            ? guestCart.getUser().getId()
//                            : null));
//
//            return new CartMessageResponse(
//                    "Guest cart merged successfully"
//            );
//        }
//
//        // If customer already has a cart, merge guest items into it.
//        List<CartItem> guestItems =
//                cartItemRepository.findAllByCart_Id(guestCart.getId());
//
//        for (CartItem guestItem : guestItems) {
//
//            ProductVariant variant = guestItem.getVariant();
//
//            if (variant == null
//                    || variant.getProduct() == null
//                    || !"ACTIVE".equalsIgnoreCase(variant.getStatus())
//                    || !"PUBLISHED".equalsIgnoreCase(
//                    variant.getProduct().getStatus())) {
//
//                cartItemRepository.delete(guestItem);
//                continue;
//            }
//
//            CartItem customerItem = cartItemRepository
//                    .findByCartAndVariantForUpdate(
//                            customerCart.getId(),
//                            variant.getId()
//                    )
//                    .orElse(null);
//
//            int customerQuantity =
//                    customerItem == null ? 0 : customerItem.getQuantity();
//
//            int finalQuantity = Math.addExact(
//                    customerQuantity,
//                    guestItem.getQuantity()
//            );
//
//            try {
//                validateStock(variant, finalQuantity);
//            } catch (ResponseStatusException e) {
//                cartItemRepository.delete(guestItem);
//                continue;
//            }
//
//            if (customerItem != null) {
//                customerItem.setQuantity(finalQuantity);
//                cartItemRepository.save(customerItem);
//                cartItemRepository.delete(guestItem);
//            } else {
//                guestItem.setCart(customerCart);
//                cartItemRepository.save(guestItem);
//            }
//        }
//
//        if (addressId != null) {
//            customerCart.setSelectedAddress(
//                    addressRepository.getReferenceById(addressId)
//            );
//        }
//
//        guestCart.setStatus("merged");
//        cartRepository.save(customerCart);
//        cartRepository.save(guestCart);
//
//        return new CartMessageResponse(
//                "Guest cart merged successfully"
//        );
//    }
    @Transactional
    public CartMessageResponse mergeGuestCart(
            Long userId,
            String guestId,
            Long addressId
    ) {

        // 1. Validate authenticated customer
        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Customer authentication is required"
            );
        }

        // 2. Validate guest ID
        if (guestId == null || guestId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Guest ID is required"
            );
        }

        // 3. Validate address ownership, if supplied
        Address selectedAddress = null;

        if (addressId != null) {
            selectedAddress = addressRepository.findById(addressId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Address not found"
                    ));

            if (selectedAddress.getUser() == null
                    || !selectedAddress.getUser().getId().equals(userId)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "This address does not belong to the customer"
                );
            }
        }

        // 4. Find the active guest cart using X-Guest-Id
        Cart guestCart = cartRepository
                .findActiveGuestCartForUpdate(guestId)
                .orElse(null);

        // 5. Find the existing customer cart
        Cart customerCart = cartRepository
                .findActiveCartForUpdate(userId)
                .orElse(null);

        // 6. No guest cart exists
        // Do not create another cart.
        if (guestCart == null) {

            if (customerCart != null && selectedAddress != null) {
                customerCart.setSelectedAddress(selectedAddress);
                cartRepository.save(customerCart);
            }

            return new CartMessageResponse(
                    "No active guest cart found. Existing customer cart retained."
            );
        }

        // 7. Guest has a cart, but customer has no existing cart.
        // Adopt the existing guest cart row.
        if (customerCart == null) {

            guestCart.setUser(
                    userRepository.getReferenceById(userId)
            );

            guestCart.setGuestId(null);
            guestCart.setStatus("ACTIVE");

            if (selectedAddress != null) {
                guestCart.setSelectedAddress(selectedAddress);
            }

            cartRepository.save(guestCart);

            return new CartMessageResponse(
                    "Guest cart successfully transferred to customer"
            );
        }

        // 8. Both guest cart and customer cart exist.
        // Merge guest cart items into the existing customer cart.
        List<CartItem> guestItems =
                cartItemRepository.findAllByCart_Id(guestCart.getId());

        for (CartItem guestItem : guestItems) {

            ProductVariant variant = guestItem.getVariant();

            // 9. Remove unavailable or unpublished products
            if (variant == null
                    || variant.getProduct() == null
                    || !"ACTIVE".equalsIgnoreCase(variant.getStatus())
                    || !"PUBLISHED".equalsIgnoreCase(
                    variant.getProduct().getStatus())) {

                cartItemRepository.delete(guestItem);
                continue;
            }

            // 10. Check whether the same variant exists in customer cart
            CartItem customerItem = cartItemRepository
                    .findByCartAndVariantForUpdate(
                            customerCart.getId(),
                            variant.getId()
                    )
                    .orElse(null);

            int customerQuantity =
                    customerItem == null
                            ? 0
                            : customerItem.getQuantity();

            int finalQuantity;

            try {
                finalQuantity = Math.addExact(
                        customerQuantity,
                        guestItem.getQuantity()
                );
            } catch (ArithmeticException e) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Cart quantity exceeds the allowed limit"
                );
            }

            // 11. Validate available stock
            try {
                validateStock(variant, finalQuantity);

            } catch (ResponseStatusException e) {

                // Preserve existing customer quantity.
                // Remove the guest item that cannot be merged.
                cartItemRepository.delete(guestItem);
                continue;
            }

            // 12. Duplicate variant: update customer quantity
            if (customerItem != null) {

                customerItem.setQuantity(finalQuantity);

                cartItemRepository.save(customerItem);

                cartItemRepository.delete(guestItem);

            } else {

                // 13. New variant: move existing guest item
                // to the existing customer cart.
                guestItem.setCart(customerCart);

                cartItemRepository.save(guestItem);
            }
        }

        // 14. Update the customer's selected address, if provided
        if (selectedAddress != null) {
            customerCart.setSelectedAddress(selectedAddress);
        }

        cartRepository.save(customerCart);

        // 15. Mark the old guest cart as merged.
        // Retain its guest ID for historical tracking.
        guestCart.setStatus("MERGED");

        cartRepository.save(guestCart);

        return new CartMessageResponse(
                "Guest cart merged successfully"
        );
    }

    private void validateStock(
            ProductVariant variant,
            int requestedQuantity
    ) {

        if (!"Inventory".equalsIgnoreCase(
                variant.getSellerType()
        )) {
            return;
        }

        List<Inventory> inventories =
                inventoryRepository.findByVariantIdForUpdate(
                        variant.getId()
                );

        int availableStock = inventories.stream()
                .mapToInt(inventory ->
                        inventory.getQuantityAvailable()
                                - inventory.getQuantityReserved()
                )
                .sum();

        if (requestedQuantity > availableStock) {
            throw new IllegalArgumentException(
                    "Only " + Math.max(0, availableStock)
                            + " units available"
            );
        }
    }

    // --------------------------------------------------
    // SELECTED PRICE
    // --------------------------------------------------

    private BigDecimal getSelectedPrice(
            ProductVariant variant
    ) {

        BigDecimal salePrice = variant.getSalePrice();

        if (salePrice != null &&
                salePrice.compareTo(BigDecimal.ZERO) > 0) {
            return salePrice;
        }

        return variant.getPrice();
    }

    // --------------------------------------------------
    // CART ITEM RESPONSE MAPPER
    // --------------------------------------------------

    private CartItemResponse toCartItemResponse(
            CartItem item,
            BigDecimal selectedPrice,
            BigDecimal itemTotal
    ) {

        ProductVariant variant = item.getVariant();
        Product product = variant.getProduct();

        List<CartImageResponse> images =
                variant.getImages() == null
                        ? List.of()
                        : variant.getImages().stream()
                          .map(image -> new CartImageResponse(
                                  image.getId().longValue(),
                                  image.getImageUrl(),
                                  image.getDisplayOrder()
                          ))
                          .toList();

        CartProductResponse productResponse =
                new CartProductResponse(
                        product.getId(),
                        product.getProductName()
                );

        CartVariantResponse variantResponse =
                new CartVariantResponse(
                        variant.getId(),
                        variant.getSku(),
                        variant.getColor(),
                        variant.getSize(),
                        variant.getPrice(),
                        variant.getSalePrice(),
                        selectedPrice,
                        variant.getStatus()
                );

        return new CartItemResponse(
                item.getId(),
                variant.getId(),
                item.getQuantity(),
                item.getSize(),
                productResponse,
                variantResponse,
                images,
                itemTotal
        );
    }
}
