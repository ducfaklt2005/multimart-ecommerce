package com.multimart.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AddressForm {

    private Long id;

    @NotBlank(message = "Vui lòng nhập tên người nhận")
    @Size(max = 120)
    private String recipientName;

    @NotBlank(message = "Vui lòng nhập số điện thoại")
    @Pattern(regexp = "^(0|\\+84)[0-9]{9,10}$", message = "Số điện thoại không hợp lệ")
    private String phone;

    @NotBlank(message = "Vui lòng chọn tỉnh/thành phố")
    @Size(max = 100)
    private String province;

    @NotBlank(message = "Vui lòng nhập phường/xã")
    @Size(max = 120)
    private String ward;

    @NotBlank(message = "Vui lòng nhập địa chỉ chi tiết (số nhà, đường)")
    @Size(max = 255)
    private String detail;

    private boolean defaultAddress;

    /** Trang cần quay về sau khi lưu (vd: /checkout). */
    private String redirect;
}
