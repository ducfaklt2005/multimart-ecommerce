package com.multimart.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

@Getter
@Setter
public class BannerForm {

    private Long id;

    @NotBlank(message = "Vui lòng nhập tiêu đề")
    @Size(max = 150)
    private String title;

    @Size(max = 300)
    private String subtitle;

    @Size(max = 300)
    private String link;

    @Size(max = 60)
    private String buttonText;

    private int sortOrder = 0;

    private boolean active = true;

    private MultipartFile image;

    /** Cho phép nhập URL ảnh thay vì upload. */
    @Size(max = 500)
    private String imageUrl;
}
