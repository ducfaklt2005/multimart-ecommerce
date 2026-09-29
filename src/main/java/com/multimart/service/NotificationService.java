package com.multimart.service;

import com.multimart.model.Notification;
import com.multimart.model.User;
import com.multimart.model.enums.NotificationType;
import com.multimart.repository.NotificationRepository;
import com.multimart.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    @Transactional
    public void notify(User user, NotificationType type, String title, String message, String link) {
        if (user == null) return;
        Notification n = new Notification();
        n.setUser(user);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setLink(link);
        notificationRepository.save(n);
    }

    @Transactional
    public void notifyUserId(Long userId, NotificationType type, String title, String message, String link) {
        userRepository.findById(userId).ifPresent(u -> notify(u, type, title, message, link));
    }

    @Transactional(readOnly = true)
    public Page<Notification> pageFor(User user, Pageable pageable) {
        return notificationRepository.findByUserOrderByIdDesc(user, pageable);
    }

    @Transactional(readOnly = true)
    public List<Notification> latest(User user) {
        return notificationRepository.findTop6ByUserOrderByIdDesc(user);
    }

    @Transactional(readOnly = true)
    public long unreadCount(User user) {
        return notificationRepository.countByUserAndReadFalse(user);
    }

    @Transactional
    public void markAllRead(User user) {
        notificationRepository.markAllRead(user);
    }

    /** Đánh dấu đã đọc và trả về link để chuyển hướng. */
    @Transactional
    public String markRead(Long id, User user) {
        return notificationRepository.findByIdAndUser(id, user)
                .map(n -> {
                    n.setRead(true);
                    return n.getLink() == null || n.getLink().isBlank() ? "/notifications" : n.getLink();
                })
                .orElse("/notifications");
    }
}
