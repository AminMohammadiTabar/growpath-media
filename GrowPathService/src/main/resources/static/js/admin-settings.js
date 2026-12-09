/** Browser-only settings preview; persistent website configuration and DMS uploads are not implemented. */
'use strict';
(() => {
  const form = document.getElementById('site-settings-form');
  if (!form) return;

  const $ = id => document.getElementById(id);
  const storageKey = 'growthpath-site-settings-demo-v1';
  const tabs = [...document.querySelectorAll('[data-settings-tab]')];
  const panels = [...document.querySelectorAll('[data-settings-panel]')];
  const objectUrls = new Map();
  const fields = {
    contactPhone: 'settings-phone', contactEmail: 'settings-contact-email', contactAddress: 'settings-address',
    whatsapp: 'settings-whatsapp', telegram: 'settings-telegram', instagram: 'settings-instagram',
    recipientEmail: 'settings-recipient-email', colorPrimary: 'settings-color-primary',
    colorSecondary: 'settings-color-secondary', colorAccent: 'settings-color-accent'
  };
  const allowedSocialHosts = Object.freeze({
    whatsapp: ['wa.me', 'whatsapp.com', 'www.whatsapp.com'],
    telegram: ['t.me', 'telegram.me'],
    instagram: ['instagram.com', 'www.instagram.com']
  });

  /** Activates one tab and its associated panel without navigating to another page. */
  function activateTab(name, focus = false) {
    tabs.forEach(tab => {
      const selected = tab.dataset.settingsTab === name;
      tab.setAttribute('aria-selected', String(selected));
      tab.tabIndex = selected ? 0 : -1;
      if (selected && focus) tab.focus();
    });
    panels.forEach(panel => { panel.hidden = panel.dataset.settingsPanel !== name; });
  }

  tabs.forEach((tab, index) => {
    tab.addEventListener('click', () => activateTab(tab.dataset.settingsTab));
    tab.addEventListener('keydown', event => {
      let next = index;
      if (event.key === 'ArrowLeft') next = (index + 1) % tabs.length;
      else if (event.key === 'ArrowRight') next = (index - 1 + tabs.length) % tabs.length;
      else if (event.key === 'Home') next = 0;
      else if (event.key === 'End') next = tabs.length - 1;
      else return;
      event.preventDefault();
      activateTab(tabs[next].dataset.settingsTab, true);
    });
  });

  /** Restores only known, bounded text/color settings from this browser session. */
  function restoreSettings() {
    try {
      const saved = JSON.parse(sessionStorage.getItem(storageKey) || 'null');
      if (!saved || typeof saved !== 'object' || Array.isArray(saved)) return;
      Object.entries(fields).forEach(([key, id]) => {
        const value = saved[key];
        if (typeof value !== 'string' || value.length > (key === 'contactAddress' ? 500 : 320)) return;
        if (key.startsWith('color')) {
          if (/^#[0-9a-f]{6}$/i.test(value)) $(id).value = value;
        } else {
          $(id).value = value;
        }
      });
      if (typeof saved.emailEnabled === 'boolean') $('settings-email-enabled').checked = saved.emailEnabled;
    } catch { /* Invalid or blocked storage leaves the documented defaults in place. */ }
    updateEmailRecipient();
    updateColors();
  }

  /** Updates the sample website preview from the three bounded color controls. */
  function updateColors() {
    const primary = $('settings-color-primary').value.toUpperCase();
    const secondary = $('settings-color-secondary').value.toUpperCase();
    const accent = $('settings-color-accent').value.toUpperCase();
    $('settings-color-primary').nextElementSibling.value = primary;
    $('settings-color-secondary').nextElementSibling.value = secondary;
    $('settings-color-accent').nextElementSibling.value = accent;
    const preview = $('settings-site-preview');
    preview.style.setProperty('--settings-primary', primary);
    preview.style.setProperty('--settings-secondary', secondary);
    preview.style.setProperty('--settings-accent', accent);
    $('settings-preview-cta').style.backgroundColor = primary;
  }

  /** Enables the recipient field only when optional email notifications are selected. */
  function updateEmailRecipient() {
    const enabled = $('settings-email-enabled').checked;
    const recipient = $('settings-recipient-email');
    recipient.disabled = !enabled;
    recipient.required = enabled;
    $('settings-recipient-wrap').classList.toggle('is-disabled', !enabled);
  }

  /** Validates and previews a local image; the file is never transmitted to DMS. */
  function previewImage(input) {
    const file = input.files && input.files[0];
    if (!file) return true;
    const targetId = input.dataset.previewTarget;
    const target = $(targetId);
    const maxBytes = Number(input.dataset.maxBytes);
    const allowed = input.accept.split(',').map(type => type.trim().toLowerCase());
    if (!allowed.includes(file.type.toLowerCase()) || file.size === 0 || file.size > maxBytes) {
      input.value = '';
      setFeedback(`فایل «${file.name}» با نوع یا حجم مجاز این بخش سازگار نیست.`, true);
      return false;
    }
    const previousUrl = objectUrls.get(targetId);
    if (previousUrl) URL.revokeObjectURL(previousUrl);
    const url = URL.createObjectURL(file);
    objectUrls.set(targetId, url);
    let image;
    if (targetId === 'settings-banner-preview') {
      image = target.querySelector('img');
    } else {
      image = document.createElement('img');
      image.alt = targetId === 'settings-logo-preview' ? 'پیش‌نمایش لوگوی انتخاب‌شده' : 'پیش‌نمایش فاوآیکون انتخاب‌شده';
      target.replaceChildren(image);
    }
    image.src = url;
    if (targetId === 'settings-banner-preview') $('settings-preview-hero').src = url;
    const nameTarget = $(`${input.id.replace('-file', '')}-name`);
    if (nameTarget) nameTarget.textContent = file.name;
    setFeedback('پیش‌نمایش فایل محلی تغییر کرد؛ هنوز فایلی بارگذاری نشده است.', false);
    return true;
  }

  /** Checks the optional contact and social links before retaining demo settings. */
  function validateSettings() {
    const email = $('settings-contact-email');
    if (email.value && !email.checkValidity()) {
      activateTab('contact'); email.focus(); setFeedback('قالب ایمیل تماس معتبر نیست.', true); return false;
    }
    const phone = $('settings-phone').value.trim();
    if (phone && (phone.length < 7 || phone.length > 24)) {
      activateTab('contact'); $('settings-phone').focus(); setFeedback('شماره تماس باید بین ۷ تا ۲۴ نویسه باشد.', true); return false;
    }
    for (const [key, id] of [['whatsapp', 'settings-whatsapp'], ['telegram', 'settings-telegram'], ['instagram', 'settings-instagram']]) {
      const input = $(id);
      if (!input.value.trim()) continue;
      let parsed;
      try { parsed = new URL(input.value); } catch { parsed = null; }
      if (!parsed || parsed.protocol !== 'https:' || !allowedSocialHosts[key].includes(parsed.hostname.toLowerCase())) {
        activateTab('social'); input.focus(); setFeedback(`نشانی واردشده برای ${key === 'whatsapp' ? 'واتساپ' : key === 'telegram' ? 'تلگرام' : 'اینستاگرام'} معتبر نیست.`, true); return false;
      }
    }
    if ($('settings-email-enabled').checked) {
      const recipient = $('settings-recipient-email');
      if (!recipient.value.trim() || !recipient.checkValidity()) {
        activateTab('email'); recipient.focus(); setFeedback('برای دریافت ایمیلی پیام‌ها، یک ایمیل معتبر وارد کنید.', true); return false;
      }
    }
    return true;
  }

  /** Writes non-file sample values to sessionStorage and clearly reports the demo boundary. */
  function saveSettings() {
    if (!validateSettings()) return;
    const payload = Object.fromEntries(Object.entries(fields).map(([key, id]) => [key, $(id).value.trim()]));
    payload.emailEnabled = $('settings-email-enabled').checked;
    try {
      sessionStorage.setItem(storageKey, JSON.stringify(payload));
      setFeedback('تنظیمات متنی در همین نشست مرورگر ذخیره شد؛ فایل‌ها فقط پیش‌نمایش هستند و به DMS ارسال نشده‌اند.', false);
    } catch {
      setFeedback('ذخیره نشست در این مرورگر در دسترس نیست؛ تغییرات فقط تا زمان باز بودن همین صفحه باقی می‌مانند.', true);
    }
  }

  /** Shows concise Persian feedback without inserting user-controlled markup. */
  function setFeedback(message, isError) {
    const feedback = $('settings-feedback');
    feedback.textContent = message;
    feedback.classList.toggle('settings-feedback-error', isError);
    feedback.classList.toggle('settings-feedback-success', !isError);
  }

  Object.values(fields).filter(key => key.startsWith('settings-color')).forEach(id => $(id).addEventListener('input', updateColors));
  $('settings-email-enabled').addEventListener('change', updateEmailRecipient);
  ['settings-logo-file', 'settings-favicon-file', 'settings-banner-file'].forEach(id => {
    const input = $(id);
    const label = document.querySelector(`label[for="${id}"]`);
    input.addEventListener('change', event => previewImage(event.currentTarget));
    input.addEventListener('focus', () => label && label.classList.add('is-focused'));
    input.addEventListener('blur', () => label && label.classList.remove('is-focused'));
  });
  form.addEventListener('submit', event => { event.preventDefault(); saveSettings(); });
  restoreSettings();

  // Revoke object URLs when leaving the page to avoid retaining local file handles in memory.
  window.addEventListener('pagehide', () => objectUrls.forEach(url => URL.revokeObjectURL(url)), {once: true});
})();
