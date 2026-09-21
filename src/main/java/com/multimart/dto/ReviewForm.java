package com.multimart.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReviewForm {

    @NotBlank
    private String orderCode;

    @NotNull
    private Long productId;

    @NotNull(message = "Vui lòng chọn số sao")
    @Min(value = 1, message = "Tối thiểu 1 sao")
    @Max(value = 5, message = "Tối đa 5 sao")
    private Integer rating;

    @Size(max = 2000, message = "Nội dung tối đa 2000 ký tự")
    private String comment;
}
