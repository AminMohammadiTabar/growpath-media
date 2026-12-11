package com.growthpath.controller.admin;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Supplies the local-only dashboard preview; no real user, contact or analytics data. */
@Controller
public class AdminDashboardController {
    /** Redirects the administration entry URL to the dashboard. */
    @GetMapping("/admin")
    public String admin() {
        return "redirect:/admin/dashboard";
    }

    /** Renders the approved phase-one dashboard with internally consistent sample totals. */
    @GetMapping("/admin/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("dashboardActive", true);
        model.addAttribute("heading", "داشبورد مدیریتی");
        model.addAttribute("pageTitle", "داشبورد مدیریتی | مسیر رشد");
        model.addAttribute("adminName", "مدیر سایت");
        model.addAttribute("metrics", List.of(
                metric("مجموع محتوا", "۴۸", "layers", "teal", "۲۲ مقاله | ۸ خبر | ۱۸ ویدئو"),
                metric("دیدگاه‌ها", "۱۳۶", "comment", "blue", "۱۰۲ تأیید | ۲۸ در انتظار | ۶ رد"),
                metric("پیام‌های مراجعین", "۹", "mail", "amber", "۳ جدید | ۲ در حال پیگیری | ۴ رسیدگی‌شده"),
                metric("کاربران", "۹", "users", "violet", "۸ فعال | ۱ غیرفعال")));
        model.addAttribute("commentStatuses", List.of(
                Map.of("label", "تأییدشده", "count", "۱۰۲", "color", "teal"),
                Map.of("label", "در انتظار", "count", "۲۸", "color", "amber"),
                Map.of("label", "ردشده", "count", "۶", "color", "coral")));
        model.addAttribute("commentTotal", "۱۳۶");
        model.addAttribute("activities", List.of(
                activity("مقاله جدید منتشر شد", "راهکارهای افزایش تمرکز در مطالعه", "۸ دقیقه پیش", "file", "teal"),
                activity("ویدئوی جدید اضافه شد", "مدیریت استرس امتحان", "۳۰ دقیقه پیش", "video", "violet"),
                activity("پیام جدید دریافت شد", "پرسش درباره خدمات آموزشی", "۵۵ دقیقه پیش", "mail", "coral"),
                activity("دیدگاه جدید ثبت شد", "برای مقاله مهارت‌های یادگیری", "۱ ساعت پیش", "comment", "indigo")));
        model.addAttribute("messages", List.of(
                recent("مراجع نمونه ۱", "پرسش درباره دوره‌های آموزشی", "امروز ۱۰:۲۴", "جدید", "new"),
                recent("مراجع نمونه ۲", "اطلاعات خدمات تحصیلی", "امروز ۰۸:۵۷", "در حال پیگیری", "waiting"),
                recent("مراجع نمونه ۳", "بازخورد درباره محتوای سایت", "دیروز ۱۷:۲۰", "پاسخ داده‌شده", "done")));
        model.addAttribute("comments", List.of(
                recent("کاربر نمونه ۱", "مقاله: مهارت‌های مطالعه مؤثر", "امروز ۱۱:۰۵", "در انتظار", "waiting"),
                recent("کاربر نمونه ۲", "ویدئو: مدیریت استرس امتحان", "دیروز ۱۹:۴۲", "تأیید شده", "done"),
                recent("کاربر نمونه ۳", "خبر: کارگاه فرزندپروری", "دیروز ۱۵:۱۸", "تأیید شده", "done")));
        return "admin/dashboard";
    }

    /** Builds a single summary card, including a breakdown of its sample total. */
    private static Map<String, Object> metric(String label, String value, String icon, String color, String detail) {
        // Page-specific scripts refresh contact and user cards from fictional tab-local state.
        return Map.of("label", label, "value", value, "icon", icon, "color", color, "detail", detail,
                "contactMetric", "mail".equals(icon), "userMetric", "users".equals(icon));
    }

    /** Creates a display-only recent activity row, not an audit record. */
    private static Map<String, String> activity(String title, String detail, String time, String icon, String color) {
        return Map.of("title", title, "detail", detail, "time", time, "icon", icon, "color", color);
    }

    /** Reuses the same view model for recent comments and private contact messages. */
    private static Map<String, String> recent(String name, String subject, String time, String status, String state) {
        return Map.of("name", name, "subject", subject, "time", time, "status", status, "state", state);
    }
}
