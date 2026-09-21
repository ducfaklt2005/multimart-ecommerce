package com.multimart.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterForm {

    @NotBlank(message = "Vui lòng nhập họ tên")
    @Size(min = 2, max = 120, message = "Họ tên từ 2 đến 120 ký tự")
    private String fullName;

    @NotBlank(message = "Vui lòng nhập email")
    @Email(message = "Email không hợp lệ")
    @Size(max = 150)
    private String email;

    @Pattern(regexp = "^(0|\\+84)[0-9]{9,10}$", message = "Số điện thoại không hợp lệ")
    private String phone;

    @NotBlank(message = "Vui lòng nhập mật khẩu")
    @Size(min = 6, max = 64, message = "Mật khẩu từ 6 đến 64 ký tự")
    private String password;

    @NotBlank(message = "Vui lòng nhập lại mật khẩu")
    private String confirmPassword;

    @AssertTrue(message = "Bạn cần đồng ý điều khoản sử dụng")
    private boolean agree;

    @AssertTrue(message = "Mật khẩu nhập lại không khớp")
    public boolean isPasswordMatched() {
        return password == null || password.equals(confirmPassword);
    }
}
