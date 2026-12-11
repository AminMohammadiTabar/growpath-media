package com.growthpath.domain.entity;

import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * دسته‌بندی مقالات، اخبار و ویدئوها.
 * حذف دسته‌ای که محتوای وابسته دارد رد می‌شود (RESTRICT در DDL).
 */
@Entity
@Table(name = "categories")
@Getter
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** نام یکتا پس از trim فاصله‌ها؛ الزامی است. */
    @Column(nullable = false, unique = true, length = 100)
    @Setter
    private String name;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onPersist() {
        this.createdAt = Instant.now();
    }
}
