package com.multimart.repository;

import com.multimart.model.User;
import com.multimart.model.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query(value = """
            select distinct u from User u left join u.roles r
            where (:keyword is null or lower(u.fullName) like lower(concat('%', :keyword, '%'))
                   or lower(u.email) like lower(concat('%', :keyword, '%'))
                   or u.phone like concat('%', :keyword, '%'))
              and (:role is null or r = :role)
              and (:enabled is null or u.enabled = :enabled)
            order by u.id desc
            """,
            countQuery = """
            select count(distinct u) from User u left join u.roles r
            where (:keyword is null or lower(u.fullName) like lower(concat('%', :keyword, '%'))
                   or lower(u.email) like lower(concat('%', :keyword, '%'))
                   or u.phone like concat('%', :keyword, '%'))
              and (:role is null or r = :role)
              and (:enabled is null or u.enabled = :enabled)
            """)
    Page<User> search(@Param("keyword") String keyword,
                      @Param("role") Role role,
                      @Param("enabled") Boolean enabled,
                      Pageable pageable);

    @Query("select count(distinct u) from User u join u.roles r where r = :role")
    long countByRole(@Param("role") Role role);

    @Query("select u from User u join u.roles r where r = :role")
    List<User> findByRole(@Param("role") Role role);

    long countByCreatedAtAfter(LocalDateTime time);
}
