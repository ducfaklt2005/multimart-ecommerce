package com.multimart.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class PayoutForm {

    @NotNull(message = "Vui lòng nhập số tiền")
    @DecimalMin(value = "50000", message = "Số tiền rút tối thiểu 50.000₫")
    private BigDecimal amount;

    @Size(max = 300)
    private String note;
}
