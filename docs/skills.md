# راهنمای Skillهای Growth Path

Skillها دستورالعمل‌های توسعه برای ابزارهای کدنویسی هستند، نه Dependency یا قابلیت اجرایی Spring Boot.

## ساختار و اولویت

- `.agents/skills/`: نسخه مرجع، برای محیط‌هایی مانند Antigravity و ابزارهای سازگار.
- `.claude/skills/`: نسخه همسان برای Claude Code. تغییرات دو مسیر باید همگام بمانند.
- ابتدا `AGENTS.md` و سپس Skill مرتبط را بخوانید؛ تصمیم‌های تأییدشده Growth Path بر مثال‌های عمومی و قواعد پروژه قبلی مقدم‌اند.
- Skillها را بر اساس نیاز انتخاب کنید؛ اجرای فرمان‌های نمونه، تغییر وابستگی، Git commit/push، انتشار یا دستکاری Issueها خودکار یا مجاز تلقی نمی‌شود.
- مستندات عمومی قدیمی‌تر را پیش از استفاده با نسخه Java/Spring واقعی بررسی کنید. هیچ فرضی درباره قرارداد Auth/DMS پذیرفته نیست.

## نگاشت مراحل

| مرحله | Skillهای مرتبط |
| --- | --- |
| طراحی و حفظ سادگی معماری | `architecture-review`, `clean-code`, `solid-principles`, `design-patterns` (فقط هنگام نیاز) |
| کدنویسی MVC و Java | `spring-boot-patterns`, `java-code-review`, `clean-code` |
| بازبینی و تست | `adversarial-reviewer`, `test-quality`, `quality-gate-growth-path` |
| امنیت و قراردادهای بیرونی | `security-audit`, `api-contract-review`, `auth-security-mvc`, `dms-file-safety` |
| هم‌زمانی، کارایی و لاگ | `concurrency-review`, `performance-smell-detection`, `logging-patterns`, `http-observability` |
| نگهداری اختیاری | `jspecify`, `java-migration`, `maven-dependency-audit`, `git-commit`, `issue-triage`, `changelog-generator` |

## فهرست

- `adversarial-reviewer` — نسخه عمومی بسته ارسالی
- `api-contract-review` — نسخه عمومی بسته ارسالی
- `architecture-review` — نسخه عمومی بسته ارسالی
- `auth-security-mvc` — تطبیق‌یافته با Growth Path
- `changelog-generator` — نسخه عمومی بسته ارسالی
- `clean-code` — نسخه عمومی بسته ارسالی
- `concurrency-review` — نسخه عمومی بسته ارسالی
- `design-patterns` — نسخه عمومی بسته ارسالی
- `dms-file-safety` — تطبیق‌یافته با Growth Path
- `git-commit` — نسخه عمومی بسته ارسالی
- `http-observability` — تطبیق‌یافته با Growth Path
- `issue-triage` — نسخه عمومی بسته ارسالی
- `java-code-review` — نسخه عمومی بسته ارسالی
- `java-migration` — نسخه عمومی بسته ارسالی
- `jspecify` — نسخه عمومی بسته ارسالی
- `logging-patterns` — نسخه عمومی بسته ارسالی
- `maven-dependency-audit` — نسخه عمومی بسته ارسالی
- `performance-smell-detection` — نسخه عمومی بسته ارسالی
- `quality-gate-growth-path` — تطبیق‌یافته با Growth Path
- `security-audit` — نسخه عمومی بسته ارسالی
- `solid-principles` — نسخه عمومی بسته ارسالی
- `spring-boot-patterns` — نسخه عمومی بسته ارسالی
- `test-quality` — نسخه عمومی بسته ارسالی

## اصلاح سازگاری نام

نام front matter در `jspecify/SKILL.md` از `jspecify-skill` به `jspecify` اصلاح شد تا با نام پوشه برابر باشد؛ محتوای راهنما و فایل‌های پشتیبان بدون تغییر حفظ شدند. در صورت تغییر عمدی Skill، پس از همگام‌سازی دو پوشه، هش فایل‌های تغییرکرده را در `docs/skills-manifest.json` نیز به‌روزرسانی کنید.

## موارد حذف‌شده یا جایگزین‌شده

- `microservices-architect`: با تصمیم Monolith و پرهیز از پیچیدگی توزیع‌شده سازگار نیست.
- `video-kyc-development`: قواعد دامنه احراز هویت تصویری و پورت‌ها و پروژه‌های مستقل وارد نشده‌اند.
- `quality-gate-video-kyc`: با `quality-gate-growth-path` جایگزین شده است.
- `auth-security-mvc`، `dms-file-safety` و `http-observability`: نسخه جدید فقط قواعد مرتبط با این پروژه را دارد.

منبع و مجوزهای اعلام‌شده: [skill-sources.md](skill-sources.md).

اعتبارسنجی ساختاری: `python -m unittest discover -s tests -p test_skills.py -v`. این تست اجرای Skill توسط عامل یا اجرای Spring Boot نیست. برای بارگذاری Skillها ریشه Workspace را در ابزار سازگار باز کنید؛ شناسایی واقعی آن‌ها در محیط IDE کاربر هنوز بررسی نشده است.
