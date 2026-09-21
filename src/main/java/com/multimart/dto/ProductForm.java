package com.multimart.dto;

import com.multimart.model.enums.ProductStatus;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
public class ProductForm {

    private Long id;

    @NotBlank(message = "Vui lòng nhập tên sản phẩm")
    @Size(min = 5, max = 255, message = "Tên sản phẩm từ 5 đến 255 ký tự")
    private String name;

    @NotNull(message = "Vui lòng chọn danh mục")
    private Long categoryId;

    @Size(max = 120)
    private String brand;

    @Size(max = 80)
    private String sku;

    @Size(max = 500, message = "Mô tả ngắn tối đa 500 ký tự")
    private String shortDescription;

    private String description;

    @NotNull(message = "Vui lòng nhập giá bán")
    @DecimalMin(value = "1000", message = "Giá tối thiểu 1.000₫")
    @DecimalMax(value = "999999999999", message = "Giá quá lớn")
    private BigDecimal price;

    @DecimalMin(value = "0", message = "Giá khuyến mãi không hợp lệ")
    private BigDecimal salePrice;

    @NotNull(message = "Vui lòng nhập số lượng tồn kho")
    @Min(value = 0, message = "Tồn kho không được âm")
    @Max(value = 1000000, message = "Tồn kho quá lớn")
    private Integer stock;

    @NotNull
    private ProductStatus status = ProductStatus.ACTIVE;

    private boolean featured;

    private List<MultipartFile> images;

    @AssertTrue(message = "Giá khuyến mãi phải nhỏ hơn giá gốc")
    public boolean isSalePriceValid() {
        if (salePrice == null || salePrice.signum() == 0 || price == null) return true;
        return salePrice.compareTo(price) < 0;
    }
}
