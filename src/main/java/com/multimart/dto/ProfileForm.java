package com.multimart.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

@Getter
@Setter
public class ProfileForm {

    @NotBlank(message = "Vui lòng nhập họ tên")
    @Size(min = 2, max = 120, message = "Họ tên từ 2 đến 120 ký tự")
    private String fullName;

    @Pattern(regexp = "^$|^(0|\\+84)[0-9]{9,10}$", message = "Số điện thoại không hợp lệ")
    private String phone;

    private MultipartFile avatar;
}
