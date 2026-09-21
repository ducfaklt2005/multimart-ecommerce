package com.multimart.repository;

import com.multimart.model.Notification;
import com.multimart.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByUserOrderByIdDesc(User user, Pageable pageable);

    List<Notification> findTop6ByUserOrderByIdDesc(User user);

    long countByUserAndReadFalse(User user);

    Optional<Notification> findByIdAndUser(Long id, User user);

    @Modifying
    @Query("update Notification n set n.read = true where n.user = :user and n.read = false")
    void markAllRead(@Param("user") User user);
}
