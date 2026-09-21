package com.multimart.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

/** Dùng cho cả đăng ký shop mới và cập nhật thông tin shop. */
@Getter
@Setter
public class ShopForm {

    @NotBlank(message = "Vui lòng nhập tên shop")
    @Size(min = 3, max = 150, message = "Tên shop từ 3 đến 150 ký tự")
    private String name;

    @Size(max = 3000, message = "Mô tả tối đa 3000 ký tự")
    private String description;

    @NotBlank(message = "Vui lòng nhập số điện thoại liên hệ")
    @Pattern(regexp = "^(0|\\+84)[0-9]{9,10}$", message = "Số điện thoại không hợp lệ")
    private String phone;

    @Email(message = "Email không hợp lệ")
    @Size(max = 150)
    private String email;

    @NotBlank(message = "Vui lòng nhập địa chỉ kho hàng / cửa hàng")
    @Size(max = 255)
    private String address;

    private MultipartFile logo;

    private MultipartFile banner;

    @Size(max = 100)
    private String bankName;

    @Size(max = 50)
    private String bankAccountNumber;

    @Size(max = 120)
    private String bankAccountName;

    private boolean agree;
}
