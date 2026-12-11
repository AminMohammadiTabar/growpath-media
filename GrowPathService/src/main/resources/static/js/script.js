/** Public website interactions: navigation, demo contact form, articles and video gallery. */
'use strict';
(() => {
  // Responsive navigation and accessible expanded state.
  const menuButton = document.querySelector('[data-menu-toggle]');
  const menu = document.querySelector('[data-menu]');

  if (menuButton && menu) {
    menuButton.addEventListener('click', () => {
      const isOpen = menu.classList.toggle('is-open');
      menuButton.setAttribute('aria-expanded', String(isOpen));
      menuButton.setAttribute('aria-label', isOpen ? 'بستن منو' : 'باز کردن منو');
    });

    menu.querySelectorAll('a').forEach((link) => {
      link.addEventListener('click', () => {
        menu.classList.remove('is-open');
        menuButton.setAttribute('aria-expanded', 'false');
        menuButton.setAttribute('aria-label', 'باز کردن منو');
      });
    });

    document.addEventListener('click', (event) => {
      if (!menu.contains(event.target) && !menuButton.contains(event.target)) {
        menu.classList.remove('is-open');
        menuButton.setAttribute('aria-expanded', 'false');
        menuButton.setAttribute('aria-label', 'باز کردن منو');
      }
    });
  }

  // Social accounts are not configured; avoid jumping to the top of the page.
  document.querySelectorAll('[data-unconfigured-social]').forEach(link => link.addEventListener('click', event => event.preventDefault()));

  // Preselect a service when a visitor follows a service-card link.
  const subjectSelect = document.querySelector('#subject-select');
  if (subjectSelect) {
    const params = new URLSearchParams(window.location.search);
    const requestedSubject = params.get('subject');
    if (requestedSubject) {
      const matchingOption = Array.from(subjectSelect.options).find((option) => option.text.trim() === requestedSubject.trim());
      if (matchingOption) subjectSelect.value = matchingOption.value || matchingOption.text;
    }
  }

  // Clicking a card image or opening a direct fragment expands the corresponding article.
  const openArticleFragment = () => {
    const target = document.getElementById(window.location.hash.slice(1));
    if (target?.matches('details.article-details')) target.open = true;
  };
  document.querySelectorAll('a.article-image[href^="#"]').forEach(link => link.addEventListener('click', () => {
    const target = document.getElementById(link.hash.slice(1));
    if (target?.matches('details.article-details')) target.open = true;
  }));
  window.addEventListener('hashchange', openArticleFragment);
  openArticleFragment();

  // Replace a revoked or unavailable DMS cover with the bundled gallery image.
  document.querySelectorAll('[data-cover-fallback]').forEach((image) => {
    const useFallback = () => { image.src = image.dataset.coverFallback; };
    image.addEventListener('error', useFallback, { once: true });
    if (image.complete && !image.naturalWidth) {
      image.removeEventListener('error', useFallback);
      useFallback();
    }
  });

  // Play the public MP4 in the existing dialog and release it when the dialog closes.
  const videoModal = document.querySelector('#video-modal');
  const videoPlayer = document.querySelector('#media-player');
  const videoEmpty = document.querySelector('#video-empty');
  const videoTitle = document.querySelector('#video-modal-title');
  let lastVideoTrigger = null;

  const closeVideoModal = () => {
    if (!videoModal) return;
    videoModal.hidden = true;
    document.body.classList.remove('modal-open');
    if (videoPlayer) {
      videoPlayer.pause();
      videoPlayer.removeAttribute('src');
      videoPlayer.load();
      videoPlayer.hidden = true;
    }
    if (videoEmpty) videoEmpty.hidden = true;
    lastVideoTrigger?.focus();
  };

  document.querySelectorAll('[data-video-open]').forEach((trigger) => {
    trigger.addEventListener('click', () => {
      if (!videoModal) return;
      lastVideoTrigger = trigger;
      const src = trigger.dataset.videoSrc || '';
      if (videoTitle) videoTitle.textContent = trigger.dataset.videoTitle || 'پخش ویدئو';
      videoModal.hidden = false;
      document.body.classList.add('modal-open');
      if (videoEmpty) videoEmpty.hidden = true;
      if (videoPlayer && src) {
        videoPlayer.hidden = false;
        videoPlayer.onerror = () => {
          videoPlayer.hidden = true;
          if (videoEmpty) videoEmpty.hidden = false;
        };
        videoPlayer.onloadeddata = () => {
          if (videoEmpty) videoEmpty.hidden = true;
        };
        videoPlayer.src = src;
        videoPlayer.load();
      }
      videoModal.querySelector('.video-modal-close')?.focus();
    });
  });
  document.querySelectorAll('[data-video-close]').forEach((button) => button.addEventListener('click', closeVideoModal));
  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && videoModal && !videoModal.hidden) closeVideoModal();
  });

})();
