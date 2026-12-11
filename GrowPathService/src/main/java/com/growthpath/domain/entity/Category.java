package com.growthpath.domain.entity;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * دسته‌بندی مقالات، اخبار و ویدئوها.
 * حذف دسته‌ای که محتوای وابسته دارد رد می‌شود (RESTRICT در DDL).
 */
@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** نام یکتا پس از trim فاصله‌ها؛ الزامی است. */
    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onPersist() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Instant getCreatedAt() { return createdAt; }
}
