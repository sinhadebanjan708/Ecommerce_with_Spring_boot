
package com.elvero.shop.controller;

import com.elvero.shop.dto.CustomerProductDTO;
import com.elvero.shop.common.ApiResponse;
import com.elvero.shop.service.CustomerProductService;
import com.elvero.shop.security.AuthenticatedUser;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ecommerce/customer/products")
@RequiredArgsConstructor
public class CustomerProductController {

    private final CustomerProductService customerProductService;

    // ==========================================
    // GET PRODUCT VARIANTS BY PRODUCT
    // ==========================================

    @GetMapping("/{productId}/variants")
    public ResponseEntity<ApiResponse<CustomerProductDTO.CustomerProductVariantsResponse>>
    getProductVariantsByProduct(

            @PathVariable Long productId,

            @RequestParam(defaultValue = "1") Integer page,

            @RequestParam(defaultValue = "10") Integer limit,

            @AuthenticationPrincipal AuthenticatedUser user,

            @RequestHeader(value = "X-Guest-Id", required = false)
            String guestId

    ) {

        Long userId = user != null ? user.userId() : null;

        CustomerProductDTO.CustomerProductVariantsResponse result =
                customerProductService.getProductVariantsByProduct(
                        productId,
                        page,
                        limit,
                        userId,
                        guestId
                );

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Product variants fetched successfully",
                        result
                )
        );
    }

    // ==========================================
    // GET PRODUCT VARIANTS BY CATEGORY
    // ==========================================

    @GetMapping("/categories/{categoryId}/variants")
    public ResponseEntity<ApiResponse<CustomerProductDTO.CustomerProductVariantsResponse>>
    getProductVariantsByCategory(

            @PathVariable Long categoryId,

            @RequestParam(defaultValue = "1") Integer page,

            @RequestParam(defaultValue = "10") Integer limit,

            @AuthenticationPrincipal AuthenticatedUser user,

            @RequestHeader(value = "X-Guest-Id", required = false)
            String guestId

    ) {

        Long userId = user != null ? user.userId() : null;

        CustomerProductDTO.CustomerProductVariantsResponse result =
                customerProductService.getProductVariantsByCategory(
                        categoryId,
                        page,
                        limit,
                        userId,
                        guestId
                );

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Product variants fetched successfully",
                        result
                )
        );
    }

    // ==========================================
    // GET PRODUCT VARIANTS BY SUBCATEGORY
    // ==========================================

    @GetMapping("/subcategories/{subcategoryId}/variants")
    public ResponseEntity<ApiResponse<CustomerProductDTO.CustomerProductVariantsResponse>>
    getProductVariantsBySubcategory(

            @PathVariable Long subcategoryId,

            @RequestParam(defaultValue = "1") Integer page,

            @RequestParam(defaultValue = "10") Integer limit,

            @AuthenticationPrincipal AuthenticatedUser user,

            @RequestHeader(value = "X-Guest-Id", required = false)
            String guestId

    ) {

        Long userId = user != null ? user.userId() : null;

        CustomerProductDTO.CustomerProductVariantsResponse result =
                customerProductService.getProductVariantsBySubcategory(
                        subcategoryId,
                        page,
                        limit,
                        userId,
                        guestId
                );

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Product variants fetched successfully",
                        result
                )
        );
    }
}
