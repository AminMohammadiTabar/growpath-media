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

  // Demo-only contact message interaction: no message is stored or sent to a server.
  const form = document.querySelector('#contact-message-form');
  const status = document.querySelector('#form-status');
  if (form && status) {
    form.addEventListener('submit', (event) => {
      event.preventDefault();
      if (!form.reportValidity()) return;
      status.textContent = 'فرم در نسخه نمایشی بررسی شد. برای دریافت واقعی پیام‌ها، باید فرم به بک‌اند یا سرویس فرم متصل شود.';
      form.reset();
      if (subjectSelect) {
        const params = new URLSearchParams(window.location.search);
        const requestedSubject = params.get('subject');
        if (requestedSubject) {
          const option = Array.from(subjectSelect.options).find((item) => item.text.trim() === requestedSubject.trim());
          if (option) subjectSelect.value = option.value || option.text;
        }
      }
    });
  }


  // Article search and category filters.
  const articleCards = Array.from(document.querySelectorAll('[data-article-card]'));
  const articleSearch = document.querySelector('#article-search');
  const articleCount = document.querySelector('#article-count');
  const articleEmpty = document.querySelector('#article-empty');
  const articleFilterButtons = Array.from(document.querySelectorAll('[data-article-filter]'));
  let activeArticleCategory = 'all';

  const filterArticles = () => {
    if (!articleCards.length) return;
    const query = (articleSearch?.value || '').trim().toLocaleLowerCase('fa');
    let visible = 0;
    articleCards.forEach((card) => {
      const categoryMatch = activeArticleCategory === 'all' || card.dataset.category === activeArticleCategory;
      const textMatch = !query || card.textContent.toLocaleLowerCase('fa').includes(query) || (card.dataset.search || '').toLocaleLowerCase('fa').includes(query);
      const show = categoryMatch && textMatch;
      card.hidden = !show;
      if (show) visible += 1;
    });
    if (articleCount) articleCount.textContent = `${visible} مطلب`;
    if (articleEmpty) articleEmpty.hidden = visible !== 0;
  };

  articleFilterButtons.forEach((button) => {
    button.addEventListener('click', () => {
      activeArticleCategory = button.dataset.articleFilter;
      articleFilterButtons.forEach((item) => {
        const active = item === button;
        item.classList.toggle('is-active', active);
        item.setAttribute('aria-pressed', String(active));
      });
      filterArticles();
    });
  });
  articleSearch?.addEventListener('input', filterArticles);
  document.querySelector('#clear-article-search')?.addEventListener('click', () => {
    if (articleSearch) articleSearch.value = '';
    filterArticles();
    articleSearch?.focus();
  });
  filterArticles();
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

  // Instagram-inspired media grid filters.
  const mediaCards = Array.from(document.querySelectorAll('[data-media-card]'));
  const mediaFilterButtons = Array.from(document.querySelectorAll('[data-media-filter]'));
  const mediaEmpty = document.querySelector('#media-empty');
  mediaFilterButtons.forEach((button) => {
    button.addEventListener('click', () => {
      const category = button.dataset.mediaFilter;
      let visible = 0;
      mediaCards.forEach((card) => {
        const show = category === 'all' || card.dataset.category === category;
        card.hidden = !show;
        if (show) visible += 1;
      });
      mediaFilterButtons.forEach((item) => {
        const active = item === button;
        item.classList.toggle('is-active', active);
        item.setAttribute('aria-pressed', String(active));
      });
      if (mediaEmpty) mediaEmpty.hidden = visible !== 0;
    });
  });

  // Video modal: supports local MP4 files and trusted iframe embed URLs.
  const videoModal = document.querySelector('#video-modal');
  const videoPlayer = document.querySelector('#media-player');
  const videoEmbed = document.querySelector('#media-embed');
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
    if (videoEmbed) {
      videoEmbed.src = 'about:blank';
      videoEmbed.hidden = true;
    }
    if (videoEmpty) videoEmpty.hidden = false;
    lastVideoTrigger?.focus();
  };

  document.querySelectorAll('[data-video-open]').forEach((trigger) => {
    trigger.addEventListener('click', () => {
      if (!videoModal) return;
      lastVideoTrigger = trigger;
      const src = trigger.dataset.videoSrc || '';
      const kind = trigger.dataset.videoKind || 'local';
      if (videoTitle) videoTitle.textContent = trigger.dataset.videoTitle || 'پخش ویدئو';
      videoModal.hidden = false;
      document.body.classList.add('modal-open');
      if (videoEmpty) videoEmpty.hidden = false;
      if (kind === 'embed' && src && videoEmbed) {
        videoEmbed.src = src;
        videoEmbed.hidden = false;
        if (videoEmpty) videoEmpty.hidden = true;
      } else if (src && videoPlayer) {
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
