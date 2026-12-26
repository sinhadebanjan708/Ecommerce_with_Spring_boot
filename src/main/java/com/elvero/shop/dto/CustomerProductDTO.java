
package com.elvero.shop.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

public final class CustomerProductDTO {

    // ==========================================
    // PRODUCT VARIANT RESPONSE
    // ==========================================

    public record CustomerProductVariantResponse(

            Long id,

            String sku,

            String size,

            String color,

            String fit,
            Boolean wishlistSelected,
            Boolean bagSelected,
            BigDecimal price,

            @JsonProperty("sale_price")
            BigDecimal salePrice,

            String status,

            @JsonProperty("seller_type")
            String sellerType,

            CustomerProductResponse product,

            List<CustomerProductVariantImageResponse> images

    ) {
    }


    // ==========================================
    // PRODUCT RESPONSE
    // ==========================================

    public record CustomerProductResponse(

            Long id,

            String name,

            String slug,

            String status

    ) {
    }


    // ==========================================
    // VARIANT IMAGE RESPONSE
    // ==========================================

    public record CustomerProductVariantImageResponse(

            Long id,

            @JsonProperty("variant_id")
            Long variantId,

            @JsonProperty("image_url")
            String imageUrl,

            @JsonProperty("display_order")
            Integer displayOrder

    ) {
    }


    // ==========================================
    // PAGINATION RESPONSE
    // ==========================================

    public record PaginationResponse(

            int page,

            int limit,

            long total,

            @JsonProperty("total_pages")
            int totalPages,

            @JsonProperty("has_next")
            boolean hasNext,

            @JsonProperty("has_previous")
            boolean hasPrevious

    ) {
    }


    // ==========================================
    // COMPLETE VARIANTS RESPONSE
    // ==========================================

    public record CustomerProductVariantsResponse(

            Long categoryId,
            Long subcategoryId,
            List<CustomerProductVariantResponse> variants,
            int currentPage,
            int totalPages,
            long totalElements

    ) {
    }

}
