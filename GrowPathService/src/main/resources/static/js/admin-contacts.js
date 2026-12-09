/** Contact inbox and dashboard share fictional tab-local messages only. No public form data is collected. */
'use strict';
(() => {
    const $ = id => document.getElementById(id);
    const labels = Object.freeze({NEW: 'جدید', IN_PROGRESS: 'در حال پیگیری', RESOLVED: 'رسیدگی‌شده'});
    const key = 'growthpath-contacts-demo-v1';
    const number = n => n.toLocaleString('fa-IR');
    const seed = [
        ['پرسش درباره دوره‌های آموزشی', 'لطفاً اطلاعات عمومی دوره‌های فرزندپروری را اعلام کنید.', 'NEW'],
        ['اطلاعات خدمات تحصیلی', 'برای آشنایی با خدمات آموزشی راهنمایی می‌خواهم.', 'IN_PROGRESS'],
        ['بازخورد درباره محتوای سایت', 'از مطالب آموزشی سایت سپاسگزارم.', 'RESOLVED'],
        ['پرسش درباره کارگاه‌ها', 'زمان انتشار اطلاعات کارگاه‌ها چه موقع است؟', 'NEW'],
        ['پیشنهاد موضوع مقاله', 'لطفاً درباره روش‌های مطالعه مطلب منتشر کنید.', 'IN_PROGRESS'],
        ['اطلاعات تماس مجموعه', 'ساعت پاسخ‌گویی مجموعه را اعلام کنید.', 'RESOLVED'],
        ['دسترسی به ویدئوها', 'چگونه ویدئوهای آموزشی را مشاهده کنم؟', 'NEW'],
        ['پیشنهاد برای سایت', 'بخش مقالات برای من مفید بوده است.', 'RESOLVED'],
        ['پرسش عمومی', 'آیا مطالب جدید در سایت منتشر می‌شوند؟', 'RESOLVED']
    ].map(([subject, message, status], i) => ({
        id: i + 1, name: `مراجع نمونه ${number(i + 1)}`, email: i % 2 ? '' : `visitor${i + 1}@example.invalid`,
        phone: 'شماره آزمایشی', subject, message, status, note: '', date: `۱۴۰۴/۰۹/${number(20 - i)}`
    }));
    // Only editable fields are restored: unknown IDs or forged personal fields never replace the seed.
    let rows = seed;
    try {
        const saved = JSON.parse(sessionStorage.getItem(key));
        if (saved && typeof saved === 'object' && !Array.isArray(saved)) {
            rows = seed.map(row => {
                const edit = saved[row.id];
                return edit && Object.hasOwn(labels, edit.status) && typeof edit.note === 'string'
                    ? {...row, status: edit.status, note: edit.note.slice(0, 1000)} : row;
            });
        }
    } catch { /* Corrupt or unavailable storage falls back to the fictional fixtures. */ }
    const counts = () => Object.fromEntries(Object.keys(labels).map(status => [status, rows.filter(row => row.status === status).length]));
    // The dashboard uses the same demo statuses; other dashboard statistics remain illustrative.
    if ($('dashboard-contact-total')) {
        const count = counts();
        $('dashboard-contact-total').textContent = number(rows.length);
        $('dashboard-contact-breakdown').textContent = `${number(count.NEW)} جدید | ${number(count.IN_PROGRESS)} در حال پیگیری | ${number(count.RESOLVED)} رسیدگی‌شده`;
        document.querySelectorAll('#recent-messages [data-contact-summary]').forEach((item, index) => {
            const row = rows[index];
            if (!row) return;
            item.querySelector('.activity-text strong').textContent = row.name;
            item.querySelector('.activity-text span').textContent = row.subject;
            item.querySelector('small').textContent = row.date;
            const badge = item.querySelector('.status');
            badge.textContent = labels[row.status];
            badge.className = `status status-${{NEW:'new', IN_PROGRESS:'waiting', RESOLVED:'done'}[row.status]}`;
        });
    }
    if (!$('contact-rows')) return;
    const pageSize = 8;
    let page = 1, selected = null;
    const normalize = value => String(value).replace(/[يى]/g, 'ی').replace(/ك/g, 'ک').replace(/\u200c/g, '').toLowerCase().trim();
    const selectedRow = () => rows.find(row => row.id === selected);
    const dirty = () => {
        const row = selectedRow();
        return row && ($('contact-edit-status').value !== row.status || $('contact-note').value !== row.note);
    };
    const canDiscard = () => !dirty() || window.confirm('تغییرات ذخیره نشده‌اند. از آن‌ها صرف‌نظر شود؟');
    function showDetail(id) {
        selected = id;
        const row = selectedRow();
        $('contact-detail').hidden = !row;
        if (!row) return;
        // Never interpret message text, email or notes as markup or executable links.
        for (const [field, value] of Object.entries({name: row.name, email: row.email || 'ایمیل ثبت نشده', phone: row.phone, subject: row.subject, date: row.date, message: row.message})) {
            $('contact-' + field).textContent = value;
        }
        $('contact-edit-status').value = row.status;
        $('contact-note').value = row.note;
    }
    function cell(tr, value) {
        const td = document.createElement('td');
        td.textContent = value;
        tr.append(td);
        return td;
    }
    function render() {
        $('contact-count-all').textContent = number(rows.length);
        for (const [status, count] of Object.entries(counts())) $('contact-count-' + status.toLowerCase()).textContent = number(count);
        const query = normalize($('contact-search').value), status = $('contact-status').value;
        const filtered = rows.filter(row => (!status || row.status === status) && normalize([row.name, row.email, row.subject, row.message].join(' ')).includes(query))
            .sort((a, b) => $('contact-sort').value === 'new' ? a.id - b.id : b.id - a.id);
        const max = Math.max(1, Math.ceil(filtered.length / pageSize));
        page = Math.min(max, Math.max(1, page));
        const visible = filtered.slice((page - 1) * pageSize, page * pageSize);
        $('contact-rows').replaceChildren();
        for (const row of visible) {
            const tr = document.createElement('tr');
            tr.classList.toggle('selected', row.id === selected);
            cell(tr, row.name); cell(tr, row.subject); cell(tr, row.date);
            const badge = document.createElement('span');
            badge.className = 'contact-state ' + row.status; badge.textContent = labels[row.status];
            cell(tr, '').append(badge);
            const button = document.createElement('button');
            button.type = 'button'; button.className = 'article-secondary'; button.textContent = 'مشاهده';
            button.setAttribute('aria-label', 'مشاهده پیام: ' + row.subject);
            button.setAttribute('aria-pressed', String(row.id === selected));
            button.addEventListener('click', () => {
                if (row.id === selected || !canDiscard()) return;
                showDetail(row.id); render();
                $('contact-close').focus({preventScroll:true});
                if (matchMedia('(max-width: 1300px)').matches) $('contact-detail').scrollIntoView({block:'nearest'});
            });
            cell(tr, '').append(button); $('contact-rows').append(tr);
        }
        $('contact-empty').hidden = filtered.length !== 0;
        $('contact-page').textContent = `صفحه ${number(page)} از ${number(max)} · ${number(filtered.length)} پیام`;
        $('contact-prev').disabled = page === 1; $('contact-next').disabled = page === max;
    }
    // Filters do not discard an open note; it remains visible until saved or explicitly closed.
    for (const id of ['contact-search', 'contact-status', 'contact-sort']) $(id).addEventListener(id === 'contact-search' ? 'input' : 'change', () => { page = 1; render(); });
    $('contact-new-only').addEventListener('click', () => { $('contact-status').value = 'NEW'; page = 1; render(); });
    $('contact-prev').addEventListener('click', () => { page--; render(); });
    $('contact-next').addEventListener('click', () => { page++; render(); });
    $('contact-close').addEventListener('click', () => { if (canDiscard()) { showDetail(null); render(); $('contact-search').focus(); } });
    $('contact-reset').addEventListener('click', () => { showDetail(selected); $('contact-feedback').textContent = 'تغییرات ذخیره‌نشده کنار گذاشته شدند.'; });
    $('contact-review-form').addEventListener('submit', event => {
        event.preventDefault();
        const row = selectedRow(), status = $('contact-edit-status').value, note = $('contact-note').value.trim();
        if (!row || !Object.hasOwn(labels, status) || note.length > 1000) { $('contact-feedback').textContent = 'وضعیت یا یادداشت معتبر نیست.'; return; }
        rows = rows.map(item => item.id === row.id ? {...item, status, note} : item);
        let persisted = true;
        try { sessionStorage.setItem(key, JSON.stringify(Object.fromEntries(rows.map(item => [item.id, {status:item.status, note:item.note}])))); }
        catch { persisted = false; }
        showDetail(selected); render();
        $('contact-feedback').textContent = persisted ? 'تغییرات پیام نمونه در همین نشست ذخیره شد؛ هیچ پیامی ارسال نشد.' : 'تغییرات فقط در همین صفحه اعمال شد؛ ذخیره نشست در دسترس نیست.';
    });
    render();
    if (rows.length) { showDetail(rows[0].id); render(); }
})();
