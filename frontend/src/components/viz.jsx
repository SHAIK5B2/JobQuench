import { ENDED, STAGES, STAGE_LABEL, heatAt } from '../utils/heat';
import { pretty } from '../utils/format';
import { useTheme } from '../utils/theme';

/* Chart colours. Categorical hues are assigned in a fixed order (never cycled), and the palettes were checked for
   lightness band, chroma, colour-blind separation and contrast in both themes. They mirror --viz-1..8 in tokens.css. */
export const VIZ = {
  light: ['#00899B', '#F47230', '#6A4CE2', '#F2A600', '#EE7FAC', '#008A17', '#257DE0', '#EC4647'],
  dark: ['#17A8BB', '#E76624', '#9887EF', '#D28E05', '#E24D8B', '#0AAC23', '#338CED', '#EB6263'],
};
export const NEUTRAL = { light: '#8A9AAB', dark: '#7C90A5' };

export function useViz() {
  const [theme] = useTheme();
  return { theme, palette: VIZ[theme], neutral: NEUTRAL[theme] };
}

function luminance(hex) {
  const v = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255)
    .map((c) => (c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4));
  return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
}
/** White or near-black, whichever reads better on the fill (labels set inside a coloured mark). */
export function readableOn(hex) {
  const l = luminance(hex);
  const white = 1.05 / (l + 0.05);
  const black = (l + 0.05) / 0.0553;
  return white >= black ? '#FFFFFF' : '#0B0B0B';
}

/** Counts per application status laid along the heat line: filled nodes mark stages that currently hold applications. */
export function StageLadder({ counts = {}, stages = STAGES, showEnded = true }) {
  const n = stages.length;
  const values = stages.map((s) => Number(counts[s]) || 0);
  let furthest = -1;
  values.forEach((v, i) => { if (v > 0) furthest = i; });
  const ratio = furthest <= 0 ? 0 : furthest / (n - 1);
  const ended = ENDED.map((s) => [s, Number(counts[s]) || 0]).filter(([, v]) => v > 0);
  return (
    <div className="ladder" style={{ '--n': n }}>
      <div className="ladder-track" aria-hidden="true">
        {ratio > 0 && <i style={{ width: `${ratio * 100}%`, backgroundSize: `${100 / ratio}% 100%` }} />}
      </div>
      <ol className="ladder-steps" aria-label="Applications by stage">
        {stages.map((s, i) => (
          <li key={s} className={`ladder-step ${values[i] > 0 ? 'on' : ''} ${i < furthest ? 'link' : ''}`} style={{ '--c': heatAt(i / (n - 1)) }}>
            <span className="ladder-count">{values[i]}</span>
            <span className="ladder-node" aria-hidden="true" />
            <span className="ladder-label">{STAGE_LABEL[s] || pretty(s)}</span>
          </li>
        ))}
      </ol>
      {showEnded && ended.length > 0 && (
        <div className="ladder-note">
          {ended.map(([s, v]) => <span key={s}>{pretty(s)} <b>{v}</b></span>)}
        </div>
      )}
    </div>
  );
}

/** One application's position on the heat line. Applications that ended outside the happy path show a dimmed, empty line. */
export function StageTrack({ status, stages = STAGES }) {
  const n = stages.length;
  const idx = stages.indexOf(status);
  const ended = ENDED.includes(status);
  const ratio = idx <= 0 ? 0 : idx / (n - 1);
  const label = idx >= 0 ? `${STAGE_LABEL[status] || pretty(status)}, stage ${idx + 1} of ${n}` : pretty(status);
  return (
    <div className={`track ${ended ? 'is-ended' : ''}`} role="img" aria-label={label}>
      {ratio > 0 && <span className="track-fill" style={{ width: `${ratio * 100}%`, backgroundSize: `${100 / ratio}% 100%` }} />}
      {stages.map((s, i) => (
        <span key={s} className={`track-node ${i <= idx ? 'on' : ''} ${i === idx ? 'now' : ''}`} style={{ left: `${(i / (n - 1)) * 100}%`, '--c': heatAt(i / (n - 1)) }} />
      ))}
    </div>
  );
}

/**
 * Ranked horizontal bars: one thin bar per row, aligned, with the figure at the end.
 * items: [{ name, value, stage? }]. With `ordinal`, rows that carry a `stage` (0-6) take the funnel ramp; otherwise every bar uses the first chart colour.
 */
export function RankBars({ items = [], ordinal = false }) {
  const max = Math.max(1, ...items.map((i) => Number(i.value) || 0));
  return (
    <ul className="rank">
      {items.map((it, i) => {
        const v = Number(it.value) || 0;
        const step = ordinal ? Math.min(7, (it.stage ?? i) + 1) : null;
        return (
          <li key={`${it.name}-${i}`}>
            <span className="rank-name" title={it.name}>{it.name}</span>
            <span className="rank-bar"><i style={{ width: `${(v / max) * 100}%`, minWidth: v > 0 ? 4 : 0, '--bar': step ? `var(--stage-${step})` : 'var(--viz-1)' }} /></span>
            <span className="rank-val">{v}</span>
          </li>
        );
      })}
    </ul>
  );
}

/**
 * Parts of a whole as one tall segmented bar with a legend that carries the numbers.
 * Colours follow the entity (its place in `data`), not its rank. More than six parts fold the smallest into "Other".
 */
export function PartsBar({ data = [], label = 'Breakdown' }) {
  const { palette, neutral } = useViz();
  const parts = data
    .map((d, i) => ({ name: d.name, value: Number(d.value) || 0, color: palette[i % palette.length] }))
    .filter((d) => d.value > 0)
    .sort((a, b) => b.value - a.value);
  const total = parts.reduce((s, d) => s + d.value, 0);
  if (!total) return null;
  let shown = parts;
  if (parts.length > 6) {
    const rest = parts.slice(5);
    shown = [...parts.slice(0, 5), { name: `Other (${rest.length})`, value: rest.reduce((s, d) => s + d.value, 0), color: neutral }];
  }
  const pct = (v) => Math.round((v / total) * 100);
  return (
    <div>
      <div className="seg" role="img" aria-label={`${label}: ${shown.map((d) => `${d.name} ${d.value}`).join(', ')}`}>
        {shown.map((d) => (
          <span key={d.name} className="seg-part" title={`${d.name}: ${d.value}`} style={{ flex: `${d.value} 1 0`, background: d.color, color: readableOn(d.color) }}>
            {pct(d.value) >= 9 ? `${pct(d.value)}%` : ''}
          </span>
        ))}
      </div>
      <ul className="seg-legend">
        {shown.map((d) => (
          <li key={d.name}>
            <i style={{ background: d.color }} aria-hidden="true" />
            <span className="nm" title={d.name}>{d.name}</span>
            <span className="vl">{d.value}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}
