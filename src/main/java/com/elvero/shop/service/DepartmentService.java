
package com.elvero.shop.service;

import com.elvero.shop.dto.catalog.CategoryDtos;
import com.elvero.shop.dto.DepartmentDtos;
import com.elvero.shop.dto.catalog.SubcategoryDtos;

import com.elvero.shop.entity.Category;
import com.elvero.shop.entity.Department;
import com.elvero.shop.entity.Subcategory;

import com.elvero.shop.repository.CategoryRepository;
import com.elvero.shop.repository.DepartmentRepository;

import jakarta.persistence.EntityNotFoundException;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final CategoryRepository categoryRepository;

    // ==========================================
    // 1. GET ALL ACTIVE DEPARTMENTS
    // ==========================================

    public List<DepartmentDtos.DepartmentResponse> getAllDepartments() {

        List<Department> departments =
                departmentRepository.findByStatusOrderByIdAsc("ACTIVE");

        return departments.stream()
                .map(department -> new DepartmentDtos.DepartmentResponse(
                        department.getId(),
                        department.getDepartmentName(),
                        department.getSlug(),
                        department.getDescription(),
                        department.getImage()
                ))
                .toList();
    }

    // ==========================================
    // 2. GET CATEGORIES AND SUBCATEGORIES
    //    BASED ON DEPARTMENT ID
    // ==========================================

    public List<CategoryDtos.CategoryResponse> getCategoriesByDepartmentId(
            Long departmentId
    ) {

        // Validate department
        Department department = departmentRepository.findById(departmentId)
                .filter(d -> "ACTIVE".equalsIgnoreCase(d.getStatus()))
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Active department not found with ID: " + departmentId
                        )
                );

        // Fetch active categories belonging to department
        List<Category> categories =
                categoryRepository.findByDepartment_IdAndStatusOrderByIdAsc(
                        departmentId,
                        "ACTIVE"
                );

        return categories.stream()
                .map(category -> mapCategoryResponse(category, department))
                .toList();
    }

    // ==========================================
    // CATEGORY RESPONSE MAPPER
    // ==========================================

//    private CategoryDtos.CategoryResponse mapCategoryResponse(
//            Category category,
//            Department department
//    ) {
//
//        List<SubcategoryDtos.SubcategoryResponse> subcategories =
//                category.getSubcategories()
//                        .stream()
//                        .filter(subcategory ->
//                                "ACTIVE".equalsIgnoreCase(subcategory.getStatus())
//                        )
//                        .map(this::mapSubcategoryResponse)
//                        .toList();
//
//        return new CategoryDtos.CategoryResponse(
//                category.getId(),
//                category.getCategoryName(),
//                category.getSlug(),
//                category.getDescription(),
//                category.getImage(),
//                category.getStatus(),
//                department.getId(),
//                department.getDepartmentName(),
//                subcategories
//        );
//    }

    private CategoryDtos.SubcategorySummary mapSubcategorySummary(
            Subcategory subcategory
    ) {

        return new CategoryDtos.SubcategorySummary(
                subcategory.getId(),
                subcategory.getSubcategoryName(),
                subcategory.getSlug(),
                subcategory.getImage(),
                subcategory.getStatus()
        );
    }
private CategoryDtos.CategoryResponse mapCategoryResponse(
        Category category,
        Department department
) {

    List<CategoryDtos.SubcategorySummary> subcategories =
            category.getSubcategories()
                    .stream()
                    .filter(subcategory ->
                            "ACTIVE".equalsIgnoreCase(subcategory.getStatus())
                    )
                    .map(this::mapSubcategorySummary)
                    .toList();

    return new CategoryDtos.CategoryResponse(
            category.getId(),
            category.getCategoryName(),
            category.getSlug(),
            category.getDescription(),
            category.getImage(),
            category.getStatus(),
            department.getId(),
            department.getDepartmentName(),
            subcategories
    );
}
    // ==========================================
    // SUBCATEGORY RESPONSE MAPPER
    // ==========================================

    private SubcategoryDtos.SubcategoryResponse mapSubcategoryResponse(
            Subcategory subcategory
    ) {

        Category category = subcategory.getCategory();

        return new SubcategoryDtos.SubcategoryResponse(
                subcategory.getId(),
                category.getId(),
                category.getCategoryName(),
                subcategory.getSubcategoryName(),
                subcategory.getSlug(),
                subcategory.getImage(),
                subcategory.getStatus(),
                0L
        );
    }
}
