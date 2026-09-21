package com.multimart.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class SettingsForm {

    @NotBlank(message = "Vui lòng nhập tên sàn")
    @Size(max = 100)
    private String siteName;

    @NotNull(message = "Vui lòng nhập tỷ lệ hoa hồng")
    @DecimalMin(value = "0", message = "Hoa hồng không được âm")
    @DecimalMax(value = "50", message = "Hoa hồng tối đa 50%")
    private BigDecimal commissionRate;

    @NotNull(message = "Vui lòng nhập phí vận chuyển")
    @DecimalMin(value = "0")
    private BigDecimal shippingFee;

    @NotNull(message = "Vui lòng nhập ngưỡng miễn phí vận chuyển")
    @DecimalMin(value = "0")
    private BigDecimal freeShipThreshold;

    @Size(max = 30)
    private String hotline;

    @Email(message = "Email không hợp lệ")
    @Size(max = 150)
    private String supportEmail;

    @Size(max = 255)
    private String address;
}
