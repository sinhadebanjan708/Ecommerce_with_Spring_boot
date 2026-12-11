
package com.elvero.shop.service;

import com.elvero.shop.dto.CustomerProductDTO;
import com.elvero.shop.entity.*;

import com.elvero.shop.repository.CategoryRepository;
import com.elvero.shop.repository.ProductRepository;
import com.elvero.shop.repository.SubcategoryRepository;
import com.elvero.shop.repository.ProductVariantRepository;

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


    // ==========================================
    // GET VARIANTS BY CATEGORY
    // ==========================================

    public CustomerProductDTO.CustomerProductVariantsResponse getProductVariantsByCategory(
            Long categoryId,
            Integer page,
            Integer limit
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

        return buildVariantsResponse(variantIdPage);
    }


    // ==========================================
    // GET VARIANTS BY SUBCATEGORY
    // ==========================================

    public CustomerProductDTO.CustomerProductVariantsResponse getProductVariantsByProduct(
            Long productId,
            Integer page,
            Integer limit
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

        return buildVariantsResponse(variantIdPage);
    }

    public CustomerProductDTO.CustomerProductVariantsResponse getProductVariantsBySubcategory(
            Long subcategoryId,
            Integer page,
            Integer limit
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

        return buildVariantsResponse(variantIdPage);
    }


    // ==========================================
    // CREATE PAGEABLE
    // ==========================================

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
    // ==========================================

    private CustomerProductDTO.CustomerProductVariantsResponse buildVariantsResponse(
            Page<Long> variantIdPage
    ) {

        List<Long> variantIds = variantIdPage.getContent();

        List<ProductVariant> variants;

        if (variantIds.isEmpty()) {

            variants = Collections.emptyList();

        } else {

            variants =
                    productVariantRepository.findVariantsWithProductAndImages(
                            variantIds
                    );
        }


        // Restore original pagination order

        Map<Long, ProductVariant> variantMap =
                variants.stream()
                        .collect(
                                Collectors.toMap(
                                        ProductVariant::getId,
                                        Function.identity()
                                )
                        );


        // Map variants to DTO

        List<CustomerProductDTO.CustomerProductVariantResponse> variantResponses =
                variantIds.stream()
                        .map(variantMap::get)
                        .filter(Objects::nonNull)
                        .map(this::mapVariantToResponse)
                        .toList();


        // Create pagination response

        CustomerProductDTO.PaginationResponse pagination =
                new CustomerProductDTO.PaginationResponse(
                        variantIdPage.getNumber() + 1,
                        variantIdPage.getSize(),
                        variantIdPage.getTotalElements(),
                        variantIdPage.getTotalPages(),
                        variantIdPage.hasNext(),
                        variantIdPage.hasPrevious()
                );


        // Return complete response

        return new CustomerProductDTO.CustomerProductVariantsResponse(
                variantResponses,
                pagination
        );
    }


    // ==========================================
    // MAP VARIANT TO DTO
    // ==========================================

    private CustomerProductDTO.CustomerProductVariantResponse mapVariantToResponse(
            ProductVariant variant
    ) {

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


        // Return variant DTO

        return new CustomerProductDTO.CustomerProductVariantResponse(

                variant.getId(),

                variant.getSku(),

                variant.getSize(),

                variant.getColor(),

                variant.getFit(),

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
