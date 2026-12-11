package com.growthpath.domain.type;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** Fixed phase-one service catalogue; no service entity, table or administration API. */
public enum ConsultationType {
    PARENTING("parenting", "مشاوره تربیتی", "card-pink", "💗", "راهنمایی برای ارتباط مؤثر با کودک و مدیریت چالش‌های رفتاری.", "همراهی والدین برای شناخت بهتر نیازهای کودک، بهبود ارتباط والد ـ کودک و مدیریت چالش‌های رفتاری روزمره."),
    ACADEMIC("academic", "مشاوره تحصیلی", "card-yellow", "🎓", "برنامه‌ریزی، افزایش تمرکز و تقویت انگیزه برای یادگیری.", "کمک به برنامه‌ریزی درسی، هدف‌گذاری، مدیریت زمان، افزایش تمرکز و تقویت انگیزه تحصیلی."),
    EDUCATION("education", "مشاوره آموزشی", "card-purple", "📚", "شناخت روش‌های مطالعه و انتخاب شیوه‌های یادگیری مؤثر.", "شناخت شیوه‌های یادگیری و مطالعه مؤثر و انتخاب روش‌هایی متناسب با ویژگی‌های دانش‌آموز."),
    LEARNING("learning", "مشکلات یادگیری", "card-blue", "🧩", "بررسی دشواری‌های خواندن، نوشتن، ریاضی و تمرکز.", "بررسی چالش‌های یادگیری مانند خواندن، نوشتن، ریاضی و تمرکز و راهنمایی برای پیگیری مناسب."),
    PARENT_SKILLS("parent-skills", "مهارت‌های فرزندپروری", "card-green", "🌱", "تقویت مهارت‌های والدگری و رابطه‌ای امن و سازنده.", "تقویت مهارت گفت‌وگو، تعیین مرزهای سالم، تشویق مؤثر و ایجاد رابطه‌ای امن و حمایت‌گر."),
    SESSIONS("sessions", "جلسات مشاوره", "card-lilac", "💬", "جلسات فردی و خانوادگی، حضوری یا آنلاین.", "جلسات فردی و خانوادگی برای بررسی دغدغه‌ها و تدوین گام‌های بعدی؛ حضوری یا آنلاین، در صورت ارائه این امکان.");

    private final String anchor;
    private final String label;
    private final String color;
    private final String icon;
    private final String summary;
    private final String description;

    ConsultationType(String anchor, String label, String color, String icon, String summary, String description) {
        this.anchor = anchor;
        this.label = label;
        this.color = color;
        this.icon = icon;
        this.summary = summary;
        this.description = description;
    }

    /** Shares one catalogue across home, services and the public contact subject options. */
    public static List<Map<String, String>> catalogue() {
        return Arrays.stream(values()).map(ConsultationType::view).toList();
    }

    /** Returns the Persian label shared by the public form and the admin inbox. */
    public String label() {
        return label;
    }

    /** Retains the existing subject-link contract; labels are trusted enum constants, not input. */
    private Map<String, String> view() {
        return Map.of("anchor", anchor, "label", label, "color", color, "icon", icon,
                "summary", summary, "description", description,
                "contactUrl", "/contact?subject=" + label.replace(" ", "%20") + "#contact-form");
    }
}
