package com.multimart.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "shop_follows", uniqueConstraints = {
        @UniqueConstraint(name = "uk_follow_user_shop", columnNames = {"user_id", "shop_id"})
})
@Getter
@Setter
public class ShopFollow extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;
}
