import { useId } from 'react';

/** The JobQuench mark: a drop plunged into the heat scale. Each instance gets its own gradient id so it still renders when another copy is hidden. */
export default function BrandMark({ className = '', title }) {
  const id = `bm${useId().replace(/[^a-zA-Z0-9]/g, '')}`;
  return (
    <svg className={`brand-mark ${className}`} viewBox="0 0 32 32" role={title ? 'img' : undefined} aria-hidden={title ? undefined : true} focusable="false">
      {title && <title>{title}</title>}
      <defs>
        <linearGradient id={id} x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="#E4572E" />
          <stop offset="0.3" stopColor="#F0A02A" />
          <stop offset="0.55" stopColor="#D6507A" />
          <stop offset="0.78" stopColor="#7F5FD0" />
          <stop offset="1" stopColor="#00899B" />
        </linearGradient>
      </defs>
      <rect width="32" height="32" rx="9" fill={`url(#${id})`} />
      <path d="M16 6.5c0 0-7 7.6-7 12.2a7 7 0 0 0 14 0C23 14.1 16 6.5 16 6.5z" fill="#fff" fillOpacity="0.94" />
    </svg>
  );
}
