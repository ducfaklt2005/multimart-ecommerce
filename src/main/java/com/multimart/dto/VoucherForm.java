package com.multimart.dto;

import com.multimart.model.enums.DiscountType;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class VoucherForm {

    private Long id;

    @NotBlank(message = "Vui lòng nhập mã voucher")
    @Pattern(regexp = "^[A-Za-z0-9_-]{3,30}$", message = "Mã chỉ gồm chữ, số, gạch ngang/gạch dưới (3-30 ký tự)")
    private String code;

    @Size(max = 255)
    private String description;

    @NotNull
    private DiscountType discountType = DiscountType.PERCENT;

    @NotNull(message = "Vui lòng nhập giá trị giảm")
    @DecimalMin(value = "1", message = "Giá trị giảm phải lớn hơn 0")
    private BigDecimal discountValue;

    @DecimalMin(value = "0")
    private BigDecimal maxDiscount;

    @DecimalMin(value = "0")
    private BigDecimal minOrderValue = BigDecimal.ZERO;

    @NotNull
    @Min(value = 1, message = "Số lượng tối thiểu 1")
    private Integer quantity = 100;

    @NotNull
    @Min(value = 1, message = "Giới hạn mỗi khách tối thiểu 1")
    private Integer perUserLimit = 1;

    @NotNull(message = "Vui lòng chọn thời gian bắt đầu")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startAt;

    @NotNull(message = "Vui lòng chọn thời gian kết thúc")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endAt;

    private boolean active = true;

    @AssertTrue(message = "Thời gian kết thúc phải sau thời gian bắt đầu")
    public boolean isPeriodValid() {
        return startAt == null || endAt == null || endAt.isAfter(startAt);
    }

    @AssertTrue(message = "Giảm theo % phải nằm trong khoảng 1-100")
    public boolean isPercentValid() {
        if (discountType != DiscountType.PERCENT || discountValue == null) return true;
        return discountValue.compareTo(BigDecimal.valueOf(100)) <= 0;
    }
}
