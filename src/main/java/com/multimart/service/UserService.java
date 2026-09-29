package com.multimart.service;

import com.multimart.dto.PasswordForm;
import com.multimart.dto.ProfileForm;
import com.multimart.dto.RegisterForm;
import com.multimart.exception.BusinessException;
import com.multimart.exception.NotFoundException;
import com.multimart.model.User;
import com.multimart.model.enums.NotificationType;
import com.multimart.model.enums.Role;
import com.multimart.repository.UserRepository;
import com.multimart.security.PrincipalRefreshFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;
    private final PrincipalRefreshFilter principalRefreshFilter;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public User getById(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng"));
    }

    @Transactional(readOnly = true)
    public User getByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email).orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng"));
    }

    @Transactional(readOnly = true)
    public boolean emailExists(String email) {
        return userRepository.existsByEmailIgnoreCase(email);
    }

    @Transactional
    public User register(RegisterForm form) {
        if (!form.isPasswordMatched()) {
            throw new BusinessException("Mật khẩu nhập lại không khớp");
        }
        if (userRepository.existsByEmailIgnoreCase(form.getEmail())) {
            throw new BusinessException("Email đã được sử dụng");
        }
        User user = new User();
        user.setEmail(form.getEmail().trim().toLowerCase());
        user.setPassword(passwordEncoder.encode(form.getPassword()));
        user.setFullName(form.getFullName().trim());
        user.setPhone(blankToNull(form.getPhone()));
        user.getRoles().add(Role.CUSTOMER);
        user.setEnabled(true);
        User saved = userRepository.save(user);
        notificationService.notify(saved, NotificationType.SYSTEM, "Chào mừng đến với MultiMart 🎉",
                "Tài khoản và Ví MultiMart (số dư 0₫) của bạn đã được kích hoạt thành công.", "/account");
        return saved;
    }

    @Transactional
    public User updateProfile(Long userId, ProfileForm form) {
        User user = getById(userId);
        user.setFullName(form.getFullName().trim());
        user.setPhone(blankToNull(form.getPhone()));
        if (!FileStorageService.isEmpty(form.getAvatar())) {
            String old = user.getAvatar();
            user.setAvatar(fileStorageService.store(form.getAvatar(), "avatars"));
            fileStorageService.delete(old);
        }
        principalRefreshFilter.markStale(userId);
        notificationService.notify(user, NotificationType.SYSTEM, "Cập nhật hồ sơ thành công",
                "Thông tin hồ sơ cá nhân của bạn đã được cập nhật.", "/account");
        return user;
    }

    @Transactional
    public void changePassword(Long userId, PasswordForm form) {
        User user = getById(userId);
        if (!passwordEncoder.matches(form.getCurrentPassword(), user.getPassword())) {
            throw new BusinessException("Mật khẩu hiện tại không đúng");
        }
        if (!form.isPasswordMatched()) {
            throw new BusinessException("Mật khẩu nhập lại không khớp");
        }
        if (passwordEncoder.matches(form.getNewPassword(), user.getPassword())) {
            throw new BusinessException("Mật khẩu mới không được trùng với mật khẩu hiện tại");
        }
        user.setPassword(passwordEncoder.encode(form.getNewPassword()));
        notificationService.notify(user, NotificationType.SYSTEM, "Đổi mật khẩu thành công",
                "Mật khẩu tài khoản của bạn vừa được cập nhật an toàn.", "/account");
    }

    // ---------- Admin ----------

    @Transactional(readOnly = true)
    public Page<User> search(String keyword, Role role, Boolean enabled, Pageable pageable) {
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        return userRepository.search(kw, role, enabled, pageable);
    }

    @Transactional
    public void setEnabled(Long userId, boolean enabled, Long actorId) {
        if (userId.equals(actorId)) throw new BusinessException("Không thể khóa chính tài khoản của bạn");
        User user = getById(userId);
        user.setEnabled(enabled);
        principalRefreshFilter.markStale(userId);
        notificationService.notify(user, NotificationType.SYSTEM,
                enabled ? "Tài khoản đã được mở khóa" : "Tài khoản bị khóa",
                enabled ? "Tài khoản của bạn đã được Quản trị viên mở khóa." : "Tài khoản của bạn đã bị khóa do vi phạm chính sách sàn.",
                "/account");
    }

    @Transactional
    public void updateRoles(Long userId, Set<Role> roles, Long actorId) {
        User user = getById(userId);
        Set<Role> newRoles = new HashSet<>(roles == null ? Set.of() : roles);
        if (userId.equals(actorId) && !newRoles.contains(Role.ADMIN)) {
            throw new BusinessException("Không thể tự gỡ quyền quản trị của chính bạn");
        }
        if (newRoles.isEmpty()) newRoles.add(Role.CUSTOMER);
        user.setRoles(newRoles);
        principalRefreshFilter.markStale(userId);
        notificationService.notify(user, NotificationType.SYSTEM, "Cập nhật phân quyền tài khoản",
                "Quyền hạn tài khoản của bạn vừa được Quản trị viên cập nhật.", "/account");
    }

    @Transactional
    public void grantRole(User user, Role role) {
        if (user.getRoles().add(role)) {
            userRepository.save(user);
            principalRefreshFilter.markStale(user.getId());
        }
    }

    @Transactional(readOnly = true)
    public long countByRole(Role role) {
        return userRepository.countByRole(role);
    }

    @Transactional(readOnly = true)
    public long countAll() {
        return userRepository.count();
    }

    @Transactional(readOnly = true)
    public long countNewSince(LocalDateTime time) {
        return userRepository.countByCreatedAtAfter(time);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
