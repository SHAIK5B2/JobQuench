import { useEffect, useRef, useState } from 'react';
import api from '../api/client';

const SCRIPT = 'https://accounts.google.com/gsi/client';

/** Renders Google's own "Sign in with Google" button when the server has a client id configured; otherwise nothing. */
export default function GoogleSignInButton({ onCredential }) {
  const [clientId, setClientId] = useState(null);
  const box = useRef(null);
  const cb = useRef(onCredential);
  cb.current = onCredential;

  useEffect(() => {
    let live = true;
    api.get('/auth/google/config').then((r) => { if (live && r.data.enabled) setClientId(r.data.clientId); }).catch(() => {});
    return () => { live = false; };
  }, []);

  useEffect(() => {
    if (!clientId) return undefined;
    const render = () => {
      if (!window.google?.accounts?.id || !box.current) return;
      window.google.accounts.id.initialize({ client_id: clientId, callback: (r) => cb.current(r.credential) });
      window.google.accounts.id.renderButton(box.current, { theme: 'outline', size: 'large', text: 'signin_with', width: 320 });
    };
    if (window.google?.accounts?.id) { render(); return undefined; }
    let tag = document.querySelector(`script[src="${SCRIPT}"]`);
    if (!tag) { tag = document.createElement('script'); tag.src = SCRIPT; tag.async = true; document.head.appendChild(tag); }
    tag.addEventListener('load', render);
    return () => tag.removeEventListener('load', render);
  }, [clientId]);

  if (!clientId) return null;
  return (
    <div className="mt-3">
      <div className="text-center text-muted small mb-2">or</div>
      <div ref={box} className="d-flex justify-content-center" aria-label="Sign in with Google" />
    </div>
  );
}
