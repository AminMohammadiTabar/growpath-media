package com.growthpath.domain.entity;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * برچسب‌های مقالات و محتوا.
 * حذف برچسبی که محتوای وابسته دارد رد می‌شود (RESTRICT در DDL).
 */
@Entity
@Table(name = "tags")
public class Tag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** نام یکتا پس از trim فاصله‌ها؛ الزامی است. */
    @Column(nullable = false, unique = true, length = 50)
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
