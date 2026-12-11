/** Media listing, preview and upload queue shared by the demo and connected library. */
'use strict';
(() => {
  const $ = id => document.getElementById(id);
  const grid = $('media-grid');
  if (!grid) return;
  const csrf = grid.dataset.csrf;
  const cards = [...grid.querySelectorAll('.library-card')];
  const fmt = new Intl.NumberFormat('fa-IR');
  const size = bytes => bytes >= 1024 ** 2 ? `${(bytes / 1024 ** 2).toFixed(2)} MiB` : `${(bytes / 1024).toFixed(1)} KiB`;
  let page = 1, selected = null;
  const counts = {image: 0, video: 0, other: 0};
  cards.forEach(card => {
    counts[card.dataset.kind]++;
    card.querySelector('.file-size').textContent = size(Number(card.dataset.bytes));
  });
  for (const kind of Object.keys(counts)) {
    $(`media-count-${kind}`).textContent = fmt.format(counts[kind]);
    $(`group-${kind}`).textContent = fmt.format(counts[kind]);
  }
  $('group-all').textContent = fmt.format(cards.length);
  $('media-size').textContent = size(cards.reduce((total, card) => total + Number(card.dataset.bytes), 0));

  /** Release the previous video source when a selection changes or becomes invisible. */
  function select(card) {
    selected = card;
    cards.forEach(item => item.setAttribute('aria-pressed', String(item === card)));
    const video = $('detail-video'), image = $('detail-image');
    video.pause();
    if (video.hasAttribute('src')) { video.removeAttribute('src'); video.load(); }
    image.removeAttribute('src');
    $('media-detail').hidden = !card;
    $('detail-empty').hidden = Boolean(card);
    $('clear-selection').disabled = !card;
    if (!card) { $('detail-download').removeAttribute('href'); return; }
    // The server generates same-origin URLs for both bundled and scoped DMS media.
    const {name, kind, url, seconds, bytes} = card.dataset;
    $('detail-name').textContent = name;
    $('detail-kind').textContent = card.dataset.mime || (kind === 'video' ? 'ویدئو (MP4)' : 'تصویر (WebP)');
    $('detail-size').textContent = size(Number(bytes));
    $('detail-duration-row').hidden = kind !== 'video' || !seconds;
    $('detail-duration').textContent = `00:${String(seconds).padStart(2, '0')}`;
    image.hidden = kind !== 'image'; video.hidden = kind !== 'video';
    if (kind === 'image') image.src = url;
    if (kind === 'video') video.src = url;
    $('detail-download').href = url; $('detail-download').download = name;
  }

  /** Apply combined filters before pagination and keep the detail panel in sync. */
  function render() {
    const query = $('media-search').value.trim().toLowerCase();
    const kind = $('media-kind').value;
    const sorted = [...cards];
    if ($('media-sort').value === 'name') sorted.sort((a,b) => a.dataset.name.localeCompare(b.dataset.name));
    if ($('media-sort').value === 'size') sorted.sort((a,b) => Number(b.dataset.bytes) - Number(a.dataset.bytes));
    sorted.forEach(card => grid.append(card));
    const matches = sorted.filter(card => (!kind || card.dataset.kind === kind) && card.dataset.name.toLowerCase().includes(query));
    const limit = Number($('media-page-size').value), pages = Math.max(1, Math.ceil(matches.length / limit));
    page = Math.max(1, Math.min(page, pages));
    const start = (page - 1) * limit, visible = new Set(matches.slice(start, start + limit));
    cards.forEach(card => { card.hidden = !visible.has(card); });
    if (selected && !visible.has(selected)) select(null);
    $('media-empty').hidden = matches.length > 0;
    $('media-page-info').textContent = matches.length ? `نمایش ${fmt.format(start + 1)} تا ${fmt.format(Math.min(start + limit, matches.length))} از ${fmt.format(matches.length)} مورد` : '۰ مورد';
    $('media-prev').disabled = page === 1; $('media-next').disabled = page === pages;
    document.querySelectorAll('[data-group]').forEach(button => button.setAttribute('aria-pressed', String(button.dataset.group === kind)));
  }
  ['media-search','media-kind','media-sort','media-page-size'].forEach(id => $(id).addEventListener(id === 'media-search' ? 'input' : 'change', () => { page = 1; render(); }));
  document.querySelectorAll('[data-group]').forEach(button => button.addEventListener('click', () => { $('media-kind').value = button.dataset.group; page = 1; render(); }));
  $('media-prev').addEventListener('click', () => { page--; render(); });
  $('media-next').addEventListener('click', () => { page++; render(); });
  cards.forEach(card => card.addEventListener('click', () => select(card)));
  $('clear-selection').addEventListener('click', () => select(null));
  for (const mode of ['grid','list']) $(`${mode}-view`).addEventListener('click', () => {
    grid.classList.toggle('is-list', mode === 'list');
    for (const view of ['grid','list']) $(`${view}-view`).setAttribute('aria-pressed', String(view === mode));
  });
  render(); select(cards.find(card => card.dataset.kind === 'image') || null);

  const dialog = $('upload-dialog'), input = $('upload-input'), drop = $('upload-drop');
  const maxBytes = (csrf ? 50 : 500) * 1024 ** 2, maxFiles = 10;
  const allowed = new Map([['jpg','image/jpeg'],['jpeg','image/jpeg'],['png','image/png'],['webp','image/webp'],['mp4','video/mp4'],['pdf','application/pdf']]);
  if (csrf) { allowed.delete('webp'); allowed.set('webm', 'video/webm'); }
  let queue = [], checked = false, uploading = false, uploaded = false;

  /** Browser checks are UX only; actual signature, authorization and size enforcement belong to DMS. */
  function rejection(file) {
    const dot = file.name.lastIndexOf('.');
    const ext = dot > 0 ? file.name.slice(dot + 1).toLowerCase() : '';
    if (!allowed.has(ext) || (file.type && file.type !== allowed.get(ext))) return 'نوع فایل مجاز نیست';
    if (!file.size || file.size > maxBytes) return 'حجم فایل نامعتبر است';
    if (file.name.length > 255 || /[\\/\u0000-\u001f\u007f]/.test(file.name)) return 'نام فایل نامعتبر است';
    if (queue.some(item => item.name === file.name && item.size === file.size && item.lastModified === file.lastModified)) return 'فایل تکراری در صف';
    if (queue.length >= maxFiles) return 'ظرفیت صف تکمیل شده است';
    return '';
  }
  function renderQueue() {
    const list = $('upload-queue'); list.replaceChildren();
    queue.forEach((file,index) => {
      const li = document.createElement('li'), info = document.createElement('span'), name = document.createElement('strong'), meta = document.createElement('small');
      info.className = 'queue-file'; name.textContent = file.name; name.dir = 'auto'; meta.textContent = size(file.size); info.append(name,meta);
      const status = document.createElement('span'); status.className = 'queue-status'; status.textContent = checked ? 'آماده · ارسال نشده' : 'در انتظار بررسی';
      const remove = document.createElement('button'); remove.type = 'button'; remove.className = 'article-icon-button queue-remove'; remove.textContent = '×'; remove.setAttribute('aria-label', `حذف ${file.name} از صف`);
      remove.addEventListener('click', () => { queue.splice(index,1); checked = false; $('upload-feedback').textContent = ''; renderQueue(); });
      li.append(info,status,remove); list.append(li);
    });
    $('queue-count').textContent = queue.length ? `${fmt.format(queue.length)} فایل در صف (${size(queue.reduce((total,file)=>total+file.size,0))})` : 'صف خالی است';
    $('queue-clear').disabled = queue.length === 0; $('upload-prepare').disabled = !queue.length || checked;
  }
  function add(files) {
    if (uploading) return;
    const errors = [];
    for (const file of files) { const reason = rejection(file); if (reason) errors.push(`${file.name}: ${reason}`); else queue.push(file); }
    checked = false; $('upload-feedback').textContent = errors.join('\n'); renderQueue();
  }
  function resetQueue() { queue = []; checked = false; input.value = ''; $('upload-feedback').textContent = ''; renderQueue(); }
  $('open-upload').addEventListener('click', () => { resetQueue(); dialog.showModal(); });
  dialog.querySelectorAll('[data-upload-close]').forEach(button => button.addEventListener('click', () => dialog.close()));
  dialog.addEventListener('cancel', event => { if (uploading) event.preventDefault(); });
  dialog.addEventListener('close', () => { if (uploaded) location.reload(); resetQueue(); $('open-upload').focus(); });
  input.addEventListener('change', () => { add(input.files); input.value = ''; });
  drop.addEventListener('dragover', event => { event.preventDefault(); drop.classList.add('dragging'); });
  drop.addEventListener('dragleave', () => drop.classList.remove('dragging'));
  drop.addEventListener('drop', event => { event.preventDefault(); drop.classList.remove('dragging'); add(event.dataTransfer.files); });
  $('queue-clear').addEventListener('click', resetQueue);
  $('upload-prepare').addEventListener('click', async () => {
    if (!csrf) {
      checked = true; renderQueue();
      $('upload-feedback').textContent = 'بررسی اولیه انجام شد. هیچ فایلی ارسال یا ذخیره نشده است؛ اتصال DMS هنوز فعال نیست.';
      return;
    }
    if (uploading) return;
    const buttons = [...dialog.querySelectorAll('button')];
    uploading = true;
    buttons.forEach(button => { button.disabled = true; });
    const failed = [];
    $('upload-feedback').textContent = 'در حال بارگذاری فایل‌ها…';
    for (const file of queue) {
      const body = new FormData();
      body.append('file', file);
      try {
        const response = await fetch('/admin/media/upload', {
          method: 'POST', body, headers: {'X-GrowthPath-CSRF': csrf}
        });
        if (response.status === 201) uploaded = true; else failed.push(file);
      } catch {
        failed.push(file);
      }
    }
    uploading = false;
    buttons.forEach(button => { button.disabled = false; });
    queue = failed;
    if (!queue.length) { dialog.close(); return; }
    renderQueue();
    $('upload-feedback').textContent = 'فایل‌های باقی‌مانده بارگذاری نشدند. نوع و حجم آن‌ها یا وضعیت اتصال را بررسی کنید.';
  });
})();
