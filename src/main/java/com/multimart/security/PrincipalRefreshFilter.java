package com.multimart.security;

import com.multimart.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Khi vai trò / trạng thái của một user bị thay đổi bởi admin (duyệt shop, khóa tài khoản, cấp quyền),
 * phiên đăng nhập hiện tại của user đó sẽ được làm mới ở request kế tiếp mà không cần đăng nhập lại.
 */
@Component
@RequiredArgsConstructor
public class PrincipalRefreshFilter extends OncePerRequestFilter {

    private final UserRepository userRepository;
    private final SecurityContextRepository securityContextRepository;

    private final Set<Long> staleUserIds = ConcurrentHashMap.newKeySet();

    /** Đánh dấu user cần được nạp lại principal. */
    public void markStale(Long userId) {
        if (userId != null) staleUserIds.add(userId);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        SecurityContext context = SecurityContextHolder.getContext();
        Authentication auth = context.getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails details && staleUserIds.remove(details.getId())) {
            var user = userRepository.findById(details.getId()).orElse(null);
            if (user == null || !user.isEnabled()) {
                HttpSession session = request.getSession(false);
                if (session != null) session.invalidate();
                SecurityContextHolder.clearContext();
                response.sendRedirect(request.getContextPath() + "/login?locked");
                return;
            }
            CustomUserDetails fresh = new CustomUserDetails(user);
            UsernamePasswordAuthenticationToken newAuth =
                    new UsernamePasswordAuthenticationToken(fresh, auth.getCredentials(), fresh.getAuthorities());
            newAuth.setDetails(auth.getDetails());
            context.setAuthentication(newAuth);
            securityContextRepository.saveContext(context, request, response);
        }
        chain.doFilter(request, response);
    }
}
