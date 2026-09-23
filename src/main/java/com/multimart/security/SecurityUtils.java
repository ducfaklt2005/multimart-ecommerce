package com.multimart.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * Tiện ích lấy người dùng hiện tại từ SecurityContext.
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<CustomUserDetails> currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails details)) {
            return Optional.empty();
        }
        return Optional.of(details);
    }

    public static Optional<Long> currentUserId() {
        return currentUser().map(CustomUserDetails::getId);
    }

    public static boolean isAuthenticated() {
        return currentUser().isPresent();
    }
}
