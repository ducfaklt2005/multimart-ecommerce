package com.multimart.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CategoryForm {

    private Long id;

    @NotBlank(message = "Vui lòng nhập tên danh mục")
    @Size(min = 2, max = 120, message = "Tên danh mục từ 2 đến 120 ký tự")
    private String name;

    private Long parentId;

    @Size(max = 60)
    private String icon;

    private int sortOrder = 0;

    private boolean active = true;
}
