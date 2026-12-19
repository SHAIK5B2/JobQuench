// The heat scale: an application starts hot (ember) and cools into a settled offer (quench teal).
// These helpers turn a position 0..1 on that scale into a CSS colour, and describe the application pipeline.

/** The happy path of an application, in order. Mirrors utils/transitions.js. */
export const STAGES = ['APPLIED', 'UNDER_REVIEW', 'SHORTLISTED', 'INTERVIEW_SCHEDULED', 'SELECTED', 'OFFERED', 'ACCEPTED'];
export const STAGE_LABEL = {
  APPLIED: 'Applied',
  UNDER_REVIEW: 'In review',
  SHORTLISTED: 'Shortlisted',
  INTERVIEW_SCHEDULED: 'Interview',
  SELECTED: 'Selected',
  OFFERED: 'Offered',
  ACCEPTED: 'Accepted',
};
/** Statuses that end an application outside the happy path. */
export const ENDED = ['REJECTED', 'DECLINED', 'WITHDRAWN'];

// Six stops: amber to steel in one step would blend through grey, so the scale goes by way of the rose and violet
// of tempered steel. The positions match --heat-line in tokens.css.
const STOPS = [['ember', 0], ['amber', 0.26], ['rose', 0.46], ['violet', 0.64], ['steel', 0.83], ['quench', 1]];

/** CSS colour at position p (0 = ember, 1 = quench teal) on the heat scale; follows the active theme. */
export function heatAt(p) {
  const x = Math.max(0, Math.min(1, Number.isFinite(p) ? p : 0));
  for (let i = 0; i < STOPS.length - 1; i += 1) {
    const [a, pa] = STOPS[i];
    const [b, pb] = STOPS[i + 1];
    if (x <= pb) {
      const t = pb === pa ? 0 : (x - pa) / (pb - pa);
      const pct = Math.round(t * 100);
      if (pct <= 0) return `var(--heat-${a})`;
      if (pct >= 100) return `var(--heat-${b})`;
      return `color-mix(in srgb, var(--heat-${a}) ${100 - pct}%, var(--heat-${b}) ${pct}%)`;
    }
  }
  return 'var(--heat-quench)';
}

/** Index of a status on the happy path, or -1 when it is not on it. */
export const stageIndex = (status) => STAGES.indexOf(status);

// Dark-surface variants of the heat scale as plain hex, for SVG and for the always-dark landing hero.
const HEX = { ember: '#F26B3A', amber: '#F5B13D', rose: '#EA6A94', violet: '#9B7DEA', steel: '#6FA0DA', quench: '#2BB5C7' };
export const HEAT_STOPS = STOPS.map(([name, at]) => ({ at, color: HEX[name] }));

const hexToRgb = (h) => [1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16));
const rgbToHex = (c) => `#${c.map((v) => Math.round(v).toString(16).padStart(2, '0')).join('')}`;

/** Hex colour at position p (0..1) on the dark-surface heat scale. */
export function heatHex(p) {
  const x = Math.max(0, Math.min(1, Number.isFinite(p) ? p : 0));
  for (let i = 0; i < HEAT_STOPS.length - 1; i += 1) {
    const a = HEAT_STOPS[i];
    const b = HEAT_STOPS[i + 1];
    if (x <= b.at) {
      const t = b.at === a.at ? 0 : (x - a.at) / (b.at - a.at);
      const ca = hexToRgb(a.color);
      const cb = hexToRgb(b.color);
      return rgbToHex(ca.map((v, k) => v + (cb[k] - v) * t));
    }
  }
  return HEX.quench;
}
