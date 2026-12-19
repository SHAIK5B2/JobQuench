import { useCallback, useEffect, useState } from 'react';

const KEY = 'jq_theme';

/** The theme currently applied to <html> (set by the inline script in index.html before first paint). */
export function currentTheme() {
  if (typeof document === 'undefined') return 'light';
  return document.documentElement.getAttribute('data-theme') === 'dark' ? 'dark' : 'light';
}

export function applyTheme(theme, persist = true) {
  const t = theme === 'dark' ? 'dark' : 'light';
  const root = document.documentElement;
  root.setAttribute('data-theme', t);
  root.setAttribute('data-bs-theme', t);
  if (persist) {
    try { localStorage.setItem(KEY, t); } catch (e) { /* storage blocked: the choice lasts for this visit only */ }
  }
  window.dispatchEvent(new CustomEvent('jq:theme-changed', { detail: t }));
  return t;
}

/** [theme, toggle, set]. Re-renders when any component changes the theme. */
export function useTheme() {
  const [theme, setTheme] = useState(currentTheme);
  useEffect(() => {
    const h = (e) => setTheme(e.detail === 'dark' ? 'dark' : 'light');
    window.addEventListener('jq:theme-changed', h);
    return () => window.removeEventListener('jq:theme-changed', h);
  }, []);
  const set = useCallback((t) => applyTheme(t), []);
  const toggle = useCallback(() => applyTheme(currentTheme() === 'dark' ? 'light' : 'dark'), []);
  return [theme, toggle, set];
}
