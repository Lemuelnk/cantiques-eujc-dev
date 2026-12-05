(function () {
  try {
    var raw = localStorage.getItem('cantiques-eujc-preferences');
    var prefs = raw ? JSON.parse(raw) : {};
    var theme = prefs.theme || 'system';
    var isDark =
      theme === 'dark' ||
      (theme === 'system' &&
        window.matchMedia &&
        window.matchMedia('(prefers-color-scheme: dark)').matches);
    var root = document.documentElement;
    root.classList.toggle('dark', isDark);
    root.dataset.theme = isDark ? 'dark' : 'light';
    if (prefs.textScale) {
      root.style.setProperty('--reader-scale', String(prefs.textScale));
    }
  } catch (e) {
    // Ignore storage access errors in restricted contexts
  }
})();
