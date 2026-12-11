package com.growthpath.domain.repository;

import com.growthpath.domain.entity.SiteSettings;
import org.springframework.data.jpa.repository.JpaRepository;

/** دسترسی به تنها ردیف تنظیمات سایت با شناسه ۱. */
public interface SiteSettingsRepository extends JpaRepository<SiteSettings, Short> {
}
