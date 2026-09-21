package com.multimart.dto;

import com.multimart.model.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
public class CheckoutForm {

    @NotNull(message = "Vui lòng chọn địa chỉ nhận hàng")
    private Long addressId;

    @NotNull(message = "Vui lòng chọn phương thức thanh toán")
    private PaymentMethod paymentMethod = PaymentMethod.COD;

    private String voucherCode;

    /** Ghi chú cho từng shop: key = shopId. */
    private Map<Long, String> notes = new HashMap<>();
}
