import { createContext, useCallback, useContext, useMemo, useRef, useState } from 'react';

const ToastContext = createContext(null);
const ICON = { success: 'check-circle-fill', danger: 'exclamation-octagon-fill', primary: 'info-circle-fill' };

export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([]);
  const idRef = useRef(1);

  const remove = useCallback((id) => setToasts((t) => t.filter((x) => x.id !== id)), []);
  const push = useCallback((type, message) => {
    const id = idRef.current++;
    // A live update can announce the same thing twice; show it once.
    setToasts((t) => (t.some((x) => x.type === type && x.message === message) ? t : [...t, { id, type, message }]));
    setTimeout(() => remove(id), type === 'danger' ? 7000 : 4500);
  }, [remove]);

  const api = useMemo(() => ({
    success: (m) => push('success', m),
    error: (m) => push('danger', m),
    info: (m) => push('primary', m),
  }), [push]);

  return (
    <ToastContext.Provider value={api}>
      {children}
      <div className="toast-stack" role="region" aria-label="Messages" aria-live="polite">
        {toasts.map((t) => (
          <div key={t.id} className={`jq-toast t-${t.type}`} role={t.type === 'danger' ? 'alert' : 'status'}>
            <i className={`bi bi-${ICON[t.type] || ICON.primary}`} aria-hidden="true" />
            <div className="msg">{t.message}</div>
            <button type="button" className="x" aria-label="Dismiss" onClick={() => remove(t.id)}><i className="bi bi-x-lg" aria-hidden="true" /></button>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}

export const useToast = () => {
  const ctx = useContext(ToastContext);
  if (!ctx) throw new Error('useToast must be used inside ToastProvider');
  return ctx;
};
