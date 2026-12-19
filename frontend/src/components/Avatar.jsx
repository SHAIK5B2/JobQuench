import { useEffect, useState } from 'react';
import api from '../api/client';
import { initials } from '../utils/format';

const cache = new Map(); // `${userId}:${version}` -> object URL
let version = 0;

/** Tell every mounted Avatar to reload after a picture was uploaded or removed. */
export function bumpAvatars() {
  version += 1;
  window.dispatchEvent(new CustomEvent('jq:avatar-changed'));
}

/**
 * Profile picture. The image endpoint needs the JWT, so the picture is fetched with axios and shown from a blob URL.
 * Falls back to the user's initials when there is no picture or it cannot be loaded.
 */
export default function Avatar({ userId, name, hasAvatar, size = 34, className = '', style = {} }) {
  const [, setTick] = useState(0);
  const [src, setSrc] = useState(null);

  useEffect(() => {
    const h = () => setTick((t) => t + 1);
    window.addEventListener('jq:avatar-changed', h);
    return () => window.removeEventListener('jq:avatar-changed', h);
  }, []);

  useEffect(() => {
    if (!userId || !hasAvatar) { setSrc(null); return undefined; }
    const key = `${userId}:${version}`;
    if (cache.has(key)) { setSrc(cache.get(key)); return undefined; }
    let cancelled = false;
    api.get(`/users/${userId}/avatar`, { responseType: 'blob' })
      .then((r) => {
        const url = URL.createObjectURL(r.data);
        cache.set(key, url);
        if (!cancelled) setSrc(url);
      })
      .catch(() => { if (!cancelled) setSrc(null); });
    return () => { cancelled = true; };
  }, [userId, hasAvatar, version]); // eslint-disable-line react-hooks/exhaustive-deps

  const box = { width: size, height: size, fontSize: Math.max(10, size * 0.38), ...style };
  if (src) return <img src={src} alt={name ? `${name} profile` : 'Profile'} className={`avatar-img ${className}`} style={box} />;
  return <span className={`avatar ${className}`} style={box} aria-label={name}>{initials(name)}</span>;
}
