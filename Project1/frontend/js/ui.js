(function (global) {
  function ensureToastHost() {
    let el = document.getElementById('cc-toast-host');
    if (!el) {
      el = document.createElement('div');
      el.id = 'cc-toast-host';
      el.setAttribute('aria-live', 'polite');
      document.body.appendChild(el);
    }
    return el;
  }

  global.CC_UI = {
    toast(message, variant) {
      const host = ensureToastHost();
      const n = document.createElement('div');
      n.className = 'cc-toast cc-toast--' + (variant || 'info');
      n.textContent = message;
      host.appendChild(n);
      requestAnimationFrame(() => n.classList.add('cc-toast--show'));
      setTimeout(() => {
        n.classList.remove('cc-toast--show');
        setTimeout(() => n.remove(), 400);
      }, 4200);
    },

    setTheme(mode) {
      const m = mode === 'LIGHT' ? 'light' : 'dark';
      document.documentElement.setAttribute('data-theme', m);
      try {
        localStorage.setItem('cc_theme', m);
      } catch (_) {}
    },

    loadSavedTheme() {
      try {
        const t = localStorage.getItem('cc_theme');
        if (t) document.documentElement.setAttribute('data-theme', t);
      } catch (_) {}
    },

    skeleton(container) {
      if (!container) return;
      container.innerHTML =
        '<div class="cc-skeleton cc-skeleton--title"></div>' +
        '<div class="cc-skeleton cc-skeleton--line"></div>' +
        '<div class="cc-skeleton cc-skeleton--line"></div>' +
        '<div class="cc-skeleton cc-skeleton--line short"></div>';
    },
  };
})(window);
