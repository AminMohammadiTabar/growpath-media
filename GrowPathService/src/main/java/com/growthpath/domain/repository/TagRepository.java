package com.growthpath.domain.repository;

import com.growthpath.domain.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** دسترسی به برچسب‌ها؛ نام یکتاست و حذف وابسته در دیتابیس RESTRICT می‌شود. */
public interface TagRepository extends JpaRepository<Tag, Long> {

    Optional<Tag> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    List<Tag> findByNameContainingIgnoreCase(String fragment);
}
