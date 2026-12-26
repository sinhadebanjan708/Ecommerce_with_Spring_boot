
package com.elvero.shop.service;

import com.elvero.shop.dto.CustomerProductDTO;
import com.elvero.shop.entity.*;

import com.elvero.shop.repository.*;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerProductService {

    private final ProductVariantRepository productVariantRepository;

    private final CategoryRepository categoryRepository;

    private final SubcategoryRepository subcategoryRepository;

    private  final ProductRepository productRepository;
    private final WishlistRepository wishlistRepository;
    private final CartRepository cartRepository;

    private final WishlistItemRepository wishlistItemRepository;

    private final CartItemRepository cartItemRepository;
    // ==========================================
    // GET VARIANTS BY CATEGORY
    // ==========================================

    public CustomerProductDTO.CustomerProductVariantsResponse getProductVariantsByCategory(
            Long categoryId,
            Integer page,
            Integer limit,
            Long userId,
            String guestId
    ) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Category not found"
                        )
                );

        Pageable pageable = createPageable(page, limit);

        Page<Long> variantIdPage =
                productVariantRepository.findVariantIdsByCategory(
                        category.getId(),
                        pageable
                );

        return buildResponseForOwner(variantIdPage, userId, guestId, category.getId(),
                null);
    }


    // ==========================================
    // GET VARIANTS BY SUBCATEGORY
    // ==========================================

    public CustomerProductDTO.CustomerProductVariantsResponse getProductVariantsByProduct(
            Long productId,
            Integer page,
            Integer limit,
            Long userId,
            String guestId
    ) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Product not found"
                        )
                );

        Pageable pageable = createPageable(page, limit);

        Page<Long> variantIdPage =
                productVariantRepository.findVariantIdsByProduct(
                        product.getId(),
                        pageable
                );

        return buildResponseForOwner(
                variantIdPage,
                userId,
                guestId,
                product.getCategory() != null
                        ? product.getCategory().getId()
                        : null,
                product.getSubcategory() != null
                        ? product.getSubcategory().getId()
                        : null
        );
    }

    public CustomerProductDTO.CustomerProductVariantsResponse getProductVariantsBySubcategory(
            Long subcategoryId,
            Integer page,
            Integer limit,
            Long userId,
            String guestId
    ) {

        Subcategory subcategory =
                subcategoryRepository.findById(subcategoryId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Subcategory not found"
                                )
                        );

        Pageable pageable = createPageable(page, limit);

        Page<Long> variantIdPage =
                productVariantRepository.findVariantIdsBySubcategory(
                        subcategory.getId(),
                        pageable
                );

        return buildResponseForOwner(
                variantIdPage,
                userId,
                guestId,
                null,
                subcategory.getId()
        );
    }

    private CustomerProductDTO.CustomerProductVariantsResponse buildResponseForOwner(
            Page<Long> variantIdPage,
            Long userId,
            String guestId,
            Long categoryId,
            Long subcategoryId
    ) {
        Long wishlistId = null;
        Long cartId = null;

        if (userId != null) {

            wishlistId = wishlistRepository
                    .findByUser_IdAndStatus(userId, "active")
                    .map(Wishlist::getId)
                    .orElse(null);

            cartId = cartRepository
                    .findFirstByUser_IdAndStatusOrderByIdDesc(userId, "active")
                    .map(Cart::getId)
                    .orElse(null);

        } else if (guestId != null && !guestId.isBlank()) {

            wishlistId = wishlistRepository
                    .findByGuestIdAndStatus(guestId, "active")
                    .map(Wishlist::getId)
                    .orElse(null);

            cartId = cartRepository
                    .findFirstByGuestIdAndStatusOrderByIdDesc(guestId, "active")
                    .map(Cart::getId)
                    .orElse(null);
        }

        return buildVariantsResponse(
                variantIdPage,
                wishlistId,
                cartId,
                categoryId,
                subcategoryId
        );
    }
    // ==========================================
    // CREATE PAGEABLE
    // ==========================================
    private CustomerProductDTO.CustomerProductVariantsResponse buildVariantsResponse(
            Page<Long> variantIdPage,
            Long wishlistId,
            Long cartId,
            Long categoryId,
            Long subcategoryId
    ) {

        List<Long> variantIds = variantIdPage.getContent();

        List<ProductVariant> variants = variantIds.isEmpty()
                ? Collections.emptyList()
                : productVariantRepository.findVariantsWithProductAndImages(
                variantIds
        );

        // Restore original pagination order
        Map<Long, ProductVariant> variantMap =
                variants.stream()
                        .collect(Collectors.toMap(
                                ProductVariant::getId,
                                Function.identity()
                        ));

        // Map variants
        List<CustomerProductDTO.CustomerProductVariantResponse> variantResponses =
                variantIds.stream()
                        .map(variantMap::get)
                        .filter(Objects::nonNull)
                        .map(variant -> mapVariantToResponse(
                                variant,
                                wishlistId,
                                cartId
                        ))
                        .toList();

        return new CustomerProductDTO.CustomerProductVariantsResponse(
                categoryId,
                subcategoryId,
                variantResponses,
                variantIdPage.getNumber() + 1,
                variantIdPage.getTotalPages(),
                variantIdPage.getTotalElements()
        );
    }
    private Pageable createPageable(
            Integer page,
            Integer limit
    ) {

        int pageNumber = page == null ? 1 : page;

        int pageSize = limit == null ? 10 : limit;

        if (pageNumber < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page must be greater than or equal to 1"
            );
        }

        if (pageSize < 1 || pageSize > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Limit must be between 1 and 100"
            );
        }

        return PageRequest.of(
                pageNumber - 1,
                pageSize,
                Sort.by(
                        Sort.Direction.DESC,
                        "createdAt"
                )
        );
    }


    // ==========================================
    // BUILD VARIANTS RESPONSE
    // =========================================


    // ==========================================
    // MAP VARIANT TO DTO
    // ==========================================

    private CustomerProductDTO.CustomerProductVariantResponse mapVariantToResponse(
            ProductVariant variant, Long wishlistId,
            Long cartId
    ) {
        boolean wishlistSelected =
                wishlistId != null &&
                        wishlistItemRepository.existsByWishlist_IdAndVariant_Id(
                                wishlistId,
                                variant.getId()
                        );

        boolean bagSelected =
                cartId != null &&
                        cartItemRepository.findByCart_IdAndVariant_Id(
                                cartId,
                                variant.getId()
                        ).isPresent();
        System.out.println(
                "Wishlist exists: " +
                        wishlistItemRepository.existsByWishlist_IdAndVariant_Id(6L, 43L)
        );

        System.out.println(
                "Cart exists: " +
                        cartItemRepository.findByCart_IdAndVariant_Id(5L, 43L).isPresent()
        );
        // Product mapping

        CustomerProductDTO.CustomerProductResponse productResponse = null;

        if (variant.getProduct() != null) {

            var product = variant.getProduct();

            productResponse =
                    new CustomerProductDTO.CustomerProductResponse(
                            product.getId(),
                            product.getProductName(),
                            product.getSlug(),
                            product.getStatus()
                    );
        }


        // Images mapping

        List<CustomerProductDTO.CustomerProductVariantImageResponse> imageResponses =
                variant.getImages() == null
                        ? Collections.emptyList()
                        : variant.getImages()
                          .stream()
                          .sorted(
                                  Comparator.comparing(
                                          image -> image.getDisplayOrder() == null
                                                   ? Integer.MAX_VALUE
                                                   : image.getDisplayOrder()
                                  )
                          )
                          .map(this::mapImageToResponse)
                          .toList();
        System.out.println("========== VARIANT SELECTION DEBUG ==========");
        System.out.println("Variant ID: " + variant.getId());
        System.out.println("Wishlist ID: " + wishlistId);
        System.out.println("Cart ID: " + cartId);
        System.out.println("Wishlist selected: " + wishlistSelected);
        System.out.println("Bag selected: " + bagSelected);
        System.out.println("=============================================");

        // Return variant DTO

        return new CustomerProductDTO.CustomerProductVariantResponse(

                variant.getId(),

                variant.getSku(),

                variant.getSize(),

                variant.getColor(),

                variant.getFit(),
                wishlistSelected,
                bagSelected,
                variant.getPrice(),

                variant.getSalePrice(),

                variant.getStatus(),

                variant.getSellerType(),

                productResponse,

                imageResponses
        );
    }


    // ==========================================
    // MAP IMAGE TO DTO
    // ==========================================

    private CustomerProductDTO.CustomerProductVariantImageResponse mapImageToResponse(
            ProductVariantImage image
    ) {

        return new CustomerProductDTO.CustomerProductVariantImageResponse(

                image.getId().longValue(),

                image.getVariant().getId(),

                image.getImageUrl(),

                image.getDisplayOrder()

        );
    }

}
