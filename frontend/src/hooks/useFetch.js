import { useCallback, useEffect, useRef, useState } from 'react';
import api, { errorMessage } from '../api/client';

/**
 * GET helper with loading/error state. `params` changes trigger a reload; `enabled=false` skips fetching.
 * Returns { data, loading, error, reload, setData }.
 */
export default function useFetch(url, params, { enabled = true } = {}) {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(enabled);
  const [error, setError] = useState(null);
  const key = JSON.stringify(params ?? null);
  const seq = useRef(0);

  const load = useCallback(async (silent = false) => {
    if (!enabled || !url) return;
    const my = ++seq.current;
    if (!silent) { setLoading(true); setError(null); }
    try {
      const res = await api.get(url, { params: key === 'null' ? undefined : JSON.parse(key) });
      if (my === seq.current) setData(res.data);
    } catch (e) {
      if (my === seq.current && !silent) setError(errorMessage(e));
    } finally {
      if (my === seq.current) setLoading(false);
    }
  }, [url, key, enabled]);

  useEffect(() => { load(); }, [load]);
  const reload = useCallback(() => load(false), [load]); // stable; ignores any click-event argument

  // Live refresh without flicker: after any write (jq:data-changed), when a server push arrives (Layout fires jq:data-changed),
  // when the tab regains focus, and every 30 s while the tab is visible.
  useEffect(() => {
    if (!enabled || !url) return undefined;
    const refresh = () => { if (document.visibilityState !== 'hidden') load(true); };
    window.addEventListener('jq:data-changed', refresh);
    window.addEventListener('focus', refresh);
    const t = setInterval(refresh, 30000);
    return () => {
      window.removeEventListener('jq:data-changed', refresh);
      window.removeEventListener('focus', refresh);
      clearInterval(t);
    };
  }, [load, enabled, url]);

  return { data, loading, error, reload, setData };
}
