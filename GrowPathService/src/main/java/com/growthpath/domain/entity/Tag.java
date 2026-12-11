package com.growthpath.domain.entity;

import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * برچسب‌های مقالات و محتوا.
 * حذف برچسبی که محتوای وابسته دارد رد می‌شود (RESTRICT در DDL).
 */
@Entity
@Table(name = "tags")
@Getter
public class Tag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** نام یکتا پس از trim فاصله‌ها؛ الزامی است. */
    @Column(nullable = false, unique = true, length = 50)
    @Setter
    private String name;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onPersist() {
        this.createdAt = Instant.now();
    }
}
