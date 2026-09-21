package com.multimart.repository;

import com.multimart.model.Address;
import com.multimart.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AddressRepository extends JpaRepository<Address, Long> {

    List<Address> findByUserOrderByDefaultAddressDescIdDesc(User user);

    Optional<Address> findByIdAndUser(Long id, User user);

    Optional<Address> findFirstByUserAndDefaultAddressTrue(User user);

    long countByUser(User user);

    @Modifying
    @Query("update Address a set a.defaultAddress = false where a.user = :user")
    void clearDefault(@Param("user") User user);
}
