(() => {
    const storageKey = 'scanin_theme';
    const allowedThemes = new Set(['dark', 'light']);
    const savedTheme = localStorage.getItem(storageKey);
    const initialTheme = allowedThemes.has(savedTheme) ? savedTheme : 'dark';

    function applyTheme(theme) {
        if (!allowedThemes.has(theme)) return;
        document.documentElement.dataset.theme = theme;
        localStorage.setItem(storageKey, theme);
        document.querySelectorAll('[data-theme-choice]').forEach((button) => {
            button.setAttribute('aria-pressed', String(button.dataset.themeChoice === theme));
        });
    }

    applyTheme(initialTheme);
    document.querySelectorAll('[data-theme-choice]').forEach((button) => {
        button.addEventListener('click', () => applyTheme(button.dataset.themeChoice));
    });
})();
