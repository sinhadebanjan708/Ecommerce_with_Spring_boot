
package com.elvero.shop.controller;

import com.elvero.shop.common.ApiResponse;
import com.elvero.shop.dto.DepartmentDtos.DepartmentResponse;
import com.elvero.shop.dto.catalog.CategoryDtos.CategoryResponse;
import com.elvero.shop.service.DepartmentService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ecommerce/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    // ==========================================
    // GET ALL DEPARTMENTS
    // ==========================================

    @GetMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ApiResponse<List<DepartmentResponse>> getAllDepartments() {

        return ApiResponse.ok(
                "Departments fetched successfully",
                departmentService.getAllDepartments()
        );
    }

    // ==========================================
    // GET CATEGORIES AND SUBCATEGORIES
    // BY DEPARTMENT ID
    // ==========================================

    @GetMapping("/{departmentId}/categories")
//    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ApiResponse<List<CategoryResponse>> getCategoriesByDepartmentId(
            @PathVariable Long departmentId
    ) {

        return ApiResponse.ok(
                "Department categories fetched successfully",
                departmentService.getCategoriesByDepartmentId(departmentId)
        );
    }
}
