package com.elvero.shop.dto;

public class DepartmentDtos {

    public record DepartmentResponse(
            Long id,
            String departmentName,
            String slug,
            String description,
            String image
    ) {
    }
}
