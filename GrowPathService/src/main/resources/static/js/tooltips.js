/** Shared Persian hints. Event delegation also covers controls rendered after page load. */
'use strict';
(() => {
  const controls = 'button, a[href], input:not([type="hidden"]), select, textarea, summary, [data-tooltip]';
  const persian = /[\u0600-\u06ff]/u;
  const tooltip = document.createElement('div');
  tooltip.id = 'gp-tooltip';
  tooltip.className = 'gp-tooltip';
  tooltip.setAttribute('role', 'tooltip');
  tooltip.hidden = true;
  document.body.append(tooltip);
  let active = null, savedTitle = null, addedDescription = false;

  /** Extract only label text, not option values, entered data or the contents of textareas. */
  function labelText(node) {
    if (!node) return '';
    const copy = node.cloneNode(true);
    copy.querySelectorAll('input, select, textarea, svg, img, small, [aria-hidden="true"], .required-mark, em').forEach(child => child.remove());
    return copy.textContent.replace(/\s+/g, ' ').trim().replace(/^[\s←↗▶＋×]+|[\s←↗▶＋×]+$/g, '');
  }
  function hint(control) {
    const explicit = control.dataset.tooltip || control.getAttribute('aria-label') || control.getAttribute('title');
    if (explicit && persian.test(explicit)) return explicit;
    if (control.matches('input, select, textarea')) {
      const label = [...(control.labels || [])].map(labelText).find(text => persian.test(text));
      const placeholder = control.getAttribute('placeholder') || '';
      if (label) return label;
      if (persian.test(placeholder)) return placeholder;
      return control.type === 'file' ? 'انتخاب فایل' : 'تکمیل این فیلد';
    }
    const text = labelText(control);
    return persian.test(text) ? text : control.matches('a') ? 'مشاهده پیوند' : 'انجام عملیات';
  }
  function target(event) {
    const node = event.target instanceof Element ? event.target.closest(controls) : null;
    if (!node || node.matches('.sidebar-backdrop, .video-modal-backdrop') || node.closest('[hidden]')) return null;
    return node;
  }
  function hide() {
    if (!active) return;
    if (savedTitle !== null) active.setAttribute('title', savedTitle);
    if (addedDescription) {
      const rest = (active.getAttribute('aria-describedby') || '').split(/\s+/).filter(id => id && id !== tooltip.id);
      if (rest.length) active.setAttribute('aria-describedby', rest.join(' '));
      else active.removeAttribute('aria-describedby');
    }
    tooltip.hidden = true;
    active = null;
    savedTitle = null;
    addedDescription = false;
  }
  function show(control) {
    if (!control || control === active || !control.getClientRects().length) return;
    hide();
    const text = hint(control).trim().slice(0, 240);
    if (!text) return;
    active = control;
    savedTitle = control.getAttribute('title');
    // Avoid a second browser-native title bubble; restore the original on dismissal.
    // For toolbar icons whose title is their only accessible name, keep that name explicit.
    if (savedTitle && !control.getAttribute('aria-label') && control.matches('button') && !persian.test(labelText(control))) {
      control.setAttribute('aria-label', savedTitle);
    }
    if (savedTitle !== null) control.removeAttribute('title');
    const described = (control.getAttribute('aria-describedby') || '').split(/\s+/).filter(Boolean);
    if (!described.includes(tooltip.id)) {
      control.setAttribute('aria-describedby', [...described, tooltip.id].join(' '));
      addedDescription = true;
    }
    // Native modal dialogs occupy the browser top layer; mount inside the open dialog.
    (control.closest('dialog[open]') || document.body).append(tooltip);
    tooltip.textContent = text;
    tooltip.hidden = false;
    const rect = control.getBoundingClientRect();
    const size = tooltip.getBoundingClientRect();
    const left = Math.max(8, Math.min(rect.left + (rect.width - size.width) / 2, innerWidth - size.width - 8));
    const top = rect.top >= size.height + 8 ? rect.top - size.height - 6 : Math.min(rect.bottom + 6, innerHeight - size.height - 8);
    tooltip.style.left = `${left}px`;
    tooltip.style.top = `${Math.max(8, top)}px`;
  }
  // Ignore touch hover; controls retain their visible labels and ordinary tap behavior.
  document.addEventListener('pointerover', event => { if (event.pointerType !== 'touch') show(target(event)); });
  document.addEventListener('pointerout', event => { if (active && !active.contains(event.relatedTarget)) hide(); });
  document.addEventListener('focusin', event => { if (event.target.matches(':focus-visible')) show(target(event)); });
  document.addEventListener('focusout', event => { if (event.target === active) hide(); });
  document.addEventListener('keydown', event => { if (event.key === 'Escape') hide(); });
  document.addEventListener('pointerdown', hide);
  document.addEventListener('close', hide, true);
  window.addEventListener('scroll', hide, true);
  window.addEventListener('resize', hide);
})();
