/** Shared administration UI: responsive navigation, planned actions and dashboard search. */
'use strict';
(() => {
  const body = document.body;
  const toggle = document.querySelector('#sidebar-toggle');
  const backdrop = document.querySelector('.sidebar-backdrop');
  // Keep the mobile menu and its accessibility state synchronized.
  const setSidebar = open => {
    body.classList.toggle('sidebar-open', open);
    toggle?.setAttribute('aria-expanded', String(open));
  };
  toggle?.addEventListener('click', () => setSidebar(!body.classList.contains('sidebar-open')));
  backdrop?.addEventListener('click', () => setSidebar(false));
  document.addEventListener('keydown', e => { if (e.key === 'Escape') setSidebar(false); });
  // Unimplemented sections intentionally do not navigate to nonexistent URLs.
  const toast = document.querySelector('.toast');
  let toastTimer;
  document.querySelectorAll('[data-planned]').forEach(button => button.addEventListener('click', () => {
    setSidebar(false);
    if (!toast) return;
    toast.textContent = `بخش «${button.dataset.planned}» در مرحله بعد طراحی و پیاده‌سازی می‌شود.`;
    toast.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { toast.hidden = true; }, 4200);
  }));
  // Normalize common Arabic/Persian variants before matching dashboard rows.
  const normalize = s => s.replace(/ي/g, 'ی').replace(/ك/g, 'ک').replace(/\u200c/g, '').toLowerCase().trim();
  document.querySelector('#dashboard-search')?.addEventListener('input', e => {
    const query = normalize(e.target.value);
    document.querySelectorAll('.details-grid .panel').forEach(panel => {
      let visible = 0;
      panel.querySelectorAll('[data-search-row]').forEach(row => {
        row.hidden = !normalize(row.textContent).includes(query);
        if (!row.hidden) visible++;
      });
      const empty = panel.querySelector('.empty-search');
      if (empty) empty.hidden = visible > 0;
    });
  });
  // Focus the visual attention on the requested dashboard panel.
  document.querySelectorAll('[data-jump]').forEach(button => button.addEventListener('click', () => {
    const target = document.getElementById(button.dataset.jump);
    if (!target) return;
    target.scrollIntoView({behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth', block:'center'});
    target.classList.add('highlight-panel');
    setTimeout(() => target.classList.remove('highlight-panel'), 1800);
  }));
})();
