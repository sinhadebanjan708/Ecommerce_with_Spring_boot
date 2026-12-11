package com.elvero.shop.repository;

import com.elvero.shop.entity.ProductVariant;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Repository
public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {
    @Query(
            value = """
            SELECT pv.id
            FROM ProductVariant pv
            JOIN pv.product p
            WHERE pv.status = 'ACTIVE'
              AND p.status = 'PUBLISHED'
              AND p.category.id = :categoryId
            """,

            countQuery = """
            SELECT COUNT(pv.id)
            FROM ProductVariant pv
            JOIN pv.product p
            WHERE pv.status = 'ACTIVE'
              AND p.status = 'PUBLISHED'
              AND p.category.id = :categoryId
            """
    )
    Page<Long> findVariantIdsByCategory(
            @Param("categoryId") Long categoryId,
            Pageable pageable
    );

    @Query("""
        SELECT DISTINCT v
        FROM ProductVariant v
        LEFT JOIN FETCH v.product
        LEFT JOIN FETCH v.images
        WHERE v.id = :variantId
        AND v.product.id = :productId
    """)
    Optional<ProductVariant> findVariantDetails(
            @Param("productId") Long productId,
            @Param("variantId") Long variantId
    );
    // ==========================================
    // SUBCATEGORY VARIANT IDS
    // ==========================================

    @Query(
            value = """
            SELECT pv.id
            FROM ProductVariant pv
            JOIN pv.product p
            WHERE pv.status = 'ACTIVE'
              AND p.status = 'PUBLISHED'
              AND p.subcategory.id = :subcategoryId
            """,

            countQuery = """
            SELECT COUNT(pv.id)
            FROM ProductVariant pv
            JOIN pv.product p
            WHERE pv.status = 'ACTIVE'
              AND p.status = 'PUBLISHED'
              AND p.subcategory.id = :subcategoryId
            """
    )
    Page<Long> findVariantIdsBySubcategory(
            @Param("subcategoryId") Long subcategoryId,
            Pageable pageable
    );


    // ==========================================
    // FETCH VARIANTS WITH PRODUCT AND IMAGES
    // ==========================================

    @EntityGraph(attributePaths = {
            "product",
            "images"
    })
    @Query("""
        SELECT DISTINCT pv
        FROM ProductVariant pv
        WHERE pv.id IN :variantIds
    """)
    List<ProductVariant> findVariantsWithProductAndImages(
            @Param("variantIds") List<Long> variantIds
    );
    Optional<ProductVariant> findBySku(String sku);

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Long id);

    List<ProductVariant> findByProductIdAndStatus(Long productId, String status);

    List<ProductVariant> findByProductId(Long productId);

    @Query("""
        SELECT v FROM ProductVariant v
        LEFT JOIN FETCH v.images
        WHERE v.id = :id
        """)
    Optional<ProductVariant> findByIdWithImages(@Param("id") Long id);

    @Query("""
        SELECT DISTINCT v.color FROM ProductVariant v
        JOIN v.product p
        WHERE v.status = 'active' AND v.color IS NOT NULL
          AND p.status IN :statuses
          AND (:categoryId IS NULL OR p.category.id = :categoryId)
          AND (:subcategoryId IS NULL OR p.subcategory.id = :subcategoryId)
        """)
    List<String> findDistinctColors(
            @Param("statuses") List<String> statuses,
            @Param("categoryId") Long categoryId,
            @Param("subcategoryId") Long subcategoryId);

    @Query("""
        SELECT DISTINCT v.size FROM ProductVariant v
        JOIN v.product p
        WHERE v.status = 'active' AND v.size IS NOT NULL
          AND p.status IN :statuses
          AND (:categoryId IS NULL OR p.category.id = :categoryId)
          AND (:subcategoryId IS NULL OR p.subcategory.id = :subcategoryId)
        """)
    List<String> findDistinctSizes(
            @Param("statuses") List<String> statuses,
            @Param("categoryId") Long categoryId,
            @Param("subcategoryId") Long subcategoryId);

    @Query("""
    SELECT pv.id
    FROM ProductVariant pv
    WHERE pv.product.id = :productId
    ORDER BY pv.id DESC
""")
    Page<Long> findVariantIdsByProduct(
            @Param("productId") Long productId,
            Pageable pageable
    );
    @Query("""
    SELECT v FROM ProductVariant v
    WHERE v.product.id = :productId
      AND (
          :search IS NULL
          OR LOWER(COALESCE(v.sku, '')) LIKE LOWER(CONCAT('%', :search, '%'))
          OR LOWER(COALESCE(v.color, '')) LIKE LOWER(CONCAT('%', :search, '%'))
          OR LOWER(COALESCE(v.size, '')) LIKE LOWER(CONCAT('%', :search, '%'))
          OR LOWER(COALESCE(v.fit, '')) LIKE LOWER(CONCAT('%', :search, '%'))
      )
    """)
    Page<ProductVariant> searchByProductId(
            @Param("productId") Long productId,
            @Param("search") String search,
            Pageable pageable
    );

    @Query("""
        SELECT DISTINCT v.fit FROM ProductVariant v
        JOIN v.product p
        WHERE v.status = 'active' AND v.fit IS NOT NULL
          AND p.status IN :statuses
          AND (:categoryId IS NULL OR p.category.id = :categoryId)
          AND (:subcategoryId IS NULL OR p.subcategory.id = :subcategoryId)
        """)
    List<String> findDistinctFits(
            @Param("statuses") List<String> statuses,
            @Param("categoryId") Long categoryId,
            @Param("subcategoryId") Long subcategoryId);

    Optional<ProductVariant> findByIdAndStatusAndProduct_Status(
            Long id,
            String variantStatus,
            String productStatus
    );

    @Query("""
        SELECT MIN(v.price), MAX(v.price) FROM ProductVariant v
        JOIN v.product p
        WHERE v.status = 'active'
          AND p.status IN :statuses
          AND (:categoryId IS NULL OR p.category.id = :categoryId)
          AND (:subcategoryId IS NULL OR p.subcategory.id = :subcategoryId)
        """)
    Object[] findPriceRange(
            @Param("statuses") List<String> statuses,
            @Param("categoryId") Long categoryId,
            @Param("subcategoryId") Long subcategoryId);


    Optional<ProductVariant> findByIdAndStatus(
            Long id,
            String status
    );
}


