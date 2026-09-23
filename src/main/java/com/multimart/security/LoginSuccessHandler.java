package com.multimart.security;

import com.multimart.repository.UserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;

/**
 * Sau đăng nhập: cập nhật lastLoginAt và điều hướng theo vai trò
 * (admin -> /admin, còn lại -> trang đã yêu cầu trước đó hoặc trang chủ).
 */
@Component
@RequiredArgsConstructor
public class LoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final UserRepository userRepository;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws ServletException, IOException {
        if (authentication.getPrincipal() instanceof CustomUserDetails details) {
            userRepository.findById(details.getId()).ifPresent(u -> {
                u.setLastLoginAt(LocalDateTime.now());
                userRepository.save(u);
            });
            if (details.isAdmin()) {
                setDefaultTargetUrl("/admin");
            } else if (details.isSeller()) {
                setDefaultTargetUrl("/seller/dashboard");
            } else {
                setDefaultTargetUrl("/");
            }
        }
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
