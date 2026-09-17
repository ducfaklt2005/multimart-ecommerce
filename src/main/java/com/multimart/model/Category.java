package com.multimart.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "categories", indexes = {
        @Index(name = "idx_categories_slug", columnList = "slug", unique = true)
})
@Getter
@Setter
public class Category extends BaseEntity {

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, unique = true, length = 150)
    private String slug;

    /** Class icon Bootstrap Icons, ví dụ: bi-phone */
    @Column(length = 60)
    private String icon;

    @Column(length = 500)
    private String image;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Category parent;

    @OneToMany(mappedBy = "parent")
    @OrderBy("sortOrder ASC, name ASC")
    @BatchSize(size = 64)
    private List<Category> children = new ArrayList<>();

    @Column(name = "sort_order", nullable = false)
    private int sortOrder = 0;

    @Column(nullable = false)
    private boolean active = true;

    public boolean isRoot() {
        return parent == null;
    }

    /** "Điện thoại & Phụ kiện › Tai nghe" */
    public String getFullName() {
        return parent == null ? name : parent.getName() + " › " + name;
    }
}
