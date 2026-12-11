
package com.elvero.shop.controller;

import com.elvero.shop.dto.CustomerProductDTO;
import com.elvero.shop.common.ApiResponse;
import com.elvero.shop.service.CustomerProductService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ecommerce/customer/products")
@RequiredArgsConstructor
public class CustomerProductController {

    private final CustomerProductService customerProductService;


    // ==========================================
    // GET PRODUCT VARIANTS BY CATEGORY
    // ==========================================

    @GetMapping("/{productId}/variants")
    public ResponseEntity<ApiResponse<CustomerProductDTO.CustomerProductVariantsResponse>>
    getProductVariantsByProduct(

            @PathVariable Long productId,

            @RequestParam(defaultValue = "1") Integer page,

            @RequestParam(defaultValue = "10") Integer limit

    ) {

        CustomerProductDTO.CustomerProductVariantsResponse result =
                customerProductService.getProductVariantsByProduct(
                        productId,
                        page,
                        limit
                );

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Product variants fetched successfully",
                        result
                )
        );
    }

    @GetMapping("/categories/{categoryId}/variants")
    public ResponseEntity<ApiResponse<CustomerProductDTO.CustomerProductVariantsResponse>>
    getProductVariantsByCategory(

            @PathVariable Long categoryId,

            @RequestParam(defaultValue = "1") Integer page,

            @RequestParam(defaultValue = "10") Integer limit

    ) {

        CustomerProductDTO.CustomerProductVariantsResponse result =
                customerProductService.getProductVariantsByCategory(
                        categoryId,
                        page,
                        limit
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

            @RequestParam(defaultValue = "10") Integer limit

    ) {

        CustomerProductDTO.CustomerProductVariantsResponse result =
                customerProductService.getProductVariantsBySubcategory(
                        subcategoryId,
                        page,
                        limit
                );

        return ResponseEntity.ok(
                ApiResponse.ok(
                        "Product variants fetched successfully",
                        result
                )
        );
    }

}
