package com.multimart.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class TopUpForm {

    @NotNull(message = "Vui lòng nhập số tiền cần nạp")
    @DecimalMin(value = "10000", message = "Số tiền nạp tối thiểu là 10.000₫")
    private BigDecimal amount = BigDecimal.valueOf(500000);

    @NotBlank(message = "Vui lòng chọn ngân hàng liên kết")
    @Size(max = 80)
    private String bankName = "Vietcombank";

    @NotBlank(message = "Vui lòng nhập số tài khoản / số thẻ ngân hàng")
    @Size(min = 6, max = 30, message = "Số tài khoản từ 6 đến 30 ký tự")
    private String bankAccount = "970436889900";
}
