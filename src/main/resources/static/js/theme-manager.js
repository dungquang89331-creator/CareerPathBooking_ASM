/* CareerPath | three directly visible theme buttons. No dropdown; keyboard-native controls. */
'use strict';
(() => {
  const supported = new Set(['default', 'elegant', 'premium']);
  const storageKey = 'careerpath.theme.v1';
  const html = document.documentElement;
  const safeRead = () => { try { return localStorage.getItem(storageKey); } catch { return null; } };
  const safeWrite = theme => { try { localStorage.setItem(storageKey, theme); } catch { /* private browser mode */ } };
  const fallback = supported.has(html.dataset.defaultTheme) ? html.dataset.defaultTheme : 'default';
  const normalize = theme => supported.has(theme) ? theme : fallback;
  const syncControls = current => {
    document.querySelectorAll('.theme-switcher [data-theme-option]').forEach(button => {
      const active = button.dataset.themeOption === current;
      button.setAttribute('aria-pressed', String(active));
      button.classList.toggle('is-selected', active);
    });
  };
  const apply = (theme, persist = true) => {
    const current = normalize(theme);
    const previous = html.dataset.theme;
    html.dataset.theme = current;
    syncControls(current);
    if (persist) safeWrite(current);
    if (current !== previous) {
      document.dispatchEvent(new CustomEvent('careerpath:themechange', {detail: {theme: current}}));
    }
    return current;
  };
  const mount = () => {
    apply(safeRead() ?? html.dataset.theme, false);
    document.querySelectorAll('.theme-switcher [data-theme-option]').forEach(button => {
      button.addEventListener('click', () => apply(button.dataset.themeOption));
    });
  };
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', mount, {once:true});
  else mount();
  window.addEventListener('storage', event => {
    if (event.key === storageKey || event.key === null) apply(event.newValue, false);
  });
  window.CareerPathTheme = {apply};
})();
