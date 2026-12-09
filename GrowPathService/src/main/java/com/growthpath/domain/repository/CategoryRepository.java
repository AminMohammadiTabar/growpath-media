package com.growthpath.domain.repository;

import com.growthpath.domain.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** دسترسی به دسته‌بندی‌ها؛ نام یکتاست و حذف وابسته در دیتابیس RESTRICT می‌شود. */
public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
