import { HEAT_STOPS, STAGES, STAGE_LABEL, heatHex } from '../utils/heat';

// An application cools like quenched metal: it starts hot at "applied" and settles at "accepted".
// This is an illustration of the seven stages, not data. The curve is sampled once, so the SVG needs no runtime measuring.
const W = 640;
const H = 300;
const X0 = 34;
const X1 = 606;
const Y_HOT = 40;
const Y_COOL = 250;
const BASE = 274;
const K = 3.4;
const SAMPLES = 144;

const cool = (t) => (Math.exp(-K * t) - Math.exp(-K)) / (1 - Math.exp(-K));
const at = (t) => ({ x: X0 + (X1 - X0) * t, y: Y_COOL - (Y_COOL - Y_HOT) * cool(t) });

const POINTS = Array.from({ length: SAMPLES + 1 }, (_, i) => at(i / SAMPLES));
const ARC = POINTS.reduce((acc, p, i) => { acc.push(i ? acc[i - 1] + Math.hypot(p.x - POINTS[i - 1].x, p.y - POINTS[i - 1].y) : 0); return acc; }, []);
const LEN = Math.ceil(ARC[ARC.length - 1]) + 2;
const PATH = POINTS.map((p, i) => `${i ? 'L' : 'M'}${p.x.toFixed(1)} ${p.y.toFixed(1)}`).join(' ');

const NODES = STAGES.map((stage, i) => {
  const idx = Math.round((i / (STAGES.length - 1)) * SAMPLES);
  return { stage, label: STAGE_LABEL[stage], ...POINTS[idx], color: heatHex(i / (STAGES.length - 1)), delay: 0.2 + (ARC[idx] / LEN) * 1.6 };
});
const LAST = NODES[NODES.length - 1];

export default function QuenchCurve({ compact = false, caption }) {
  return (
    <figure className={`curve-fig${compact ? ' compact' : ''}`}>
      <div className="curve-box">
        <svg className="curve play" viewBox={`0 0 ${W} ${H}`} aria-hidden="true" focusable="false">
          <defs>
            <linearGradient id="curve-heat" gradientUnits="userSpaceOnUse" x1={X0} y1="0" x2={X1} y2="0">
              {HEAT_STOPS.map((s) => <stop key={s.at} offset={s.at} stopColor={s.color} />)}
            </linearGradient>
          </defs>
          <line className="c-base" x1="18" x2="622" y1={BASE} y2={BASE} stroke="rgba(255,255,255,0.16)" />
          {NODES.map((n) => <line key={n.stage} className="c-drop" x1={n.x} x2={n.x} y1={n.y} y2={BASE} stroke="rgba(255,255,255,0.14)" strokeDasharray="2 5" />)}
          <path className="c-glow" d={PATH} fill="none" stroke="url(#curve-heat)" strokeWidth="9" strokeLinecap="round" strokeLinejoin="round" style={{ '--len': LEN }} />
          <path className="c-line" d={PATH} fill="none" stroke="url(#curve-heat)" strokeWidth="4" strokeLinecap="round" strokeLinejoin="round" style={{ '--len': LEN }} />
          {NODES.map((n, i) => (
            <circle key={n.stage} className="c-node" cx={n.x} cy={n.y} r={i === NODES.length - 1 ? 9 : 7} stroke={n.color} style={{ '--d': `${n.delay}s` }} />
          ))}
          <circle className="c-halo" cx={LAST.x} cy={LAST.y} r="12" stroke={LAST.color} />
        </svg>
        <ol className="curve-stages" aria-label="Application stages">
          {NODES.map((n) => (
            <li key={n.stage} style={{ '--x': `${(n.x / W) * 100}%`, '--c': n.color, '--d': `${n.delay}s` }}>{n.label}</li>
          ))}
        </ol>
      </div>
      {caption && <figcaption className="curve-caption">{caption}</figcaption>}
    </figure>
  );
}
