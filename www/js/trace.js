// Finger tracing: follows the same stroke paths used to build the 3D letters.
import { STROKES } from './data.js';
import { SFX } from './audio.js';

export function startTrace(canvas, L, color, onDone) {
  const ctx = canvas.getContext('2d');
  let W, H, size, ox, oy, dpr;
  const strokes = STROKES[L];
  let checkpoints = [], painted = [], current = null, done = false, hintT = 0, touched = false, raf;

  function layout() {
    dpr = Math.min(2, window.devicePixelRatio || 1);
    W = canvas.clientWidth; H = canvas.clientHeight;
    canvas.width = W * dpr; canvas.height = H * dpr; ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    size = Math.min(W * 0.72, H * 0.72); ox = (W - size) / 2; oy = (H - size) / 2;
    checkpoints = [];
    strokes.forEach((st, si) => {
      for (let i = 0; i < st.length - 1; i++) {
        const a = map(st[i]), b = map(st[i + 1]), len = Math.hypot(b[0] - a[0], b[1] - a[1]);
        const n = Math.max(1, Math.round(len / (size * 0.06)));
        for (let k = 0; k <= n; k++) checkpoints.push({ x: a[0] + (b[0] - a[0]) * (k / n), y: a[1] + (b[1] - a[1]) * (k / n), hit: false, si });
      }
    });
  }
  const map = ([x, y]) => [ox + (0.1 + x * 0.8) * size, oy + (0.9 - y * 0.8) * size];

  function pathOf(st) { ctx.beginPath(); st.forEach((p, i) => { const [x, y] = map(p); i ? ctx.lineTo(x, y) : ctx.moveTo(x, y); }); }

  function draw() {
    ctx.clearRect(0, 0, W, H);
    ctx.lineCap = 'round'; ctx.lineJoin = 'round';
    // soft guide
    strokes.forEach(st => { pathOf(st); ctx.strokeStyle = 'rgba(255,255,255,0.92)'; ctx.lineWidth = size * 0.17; ctx.stroke(); });
    strokes.forEach(st => { pathOf(st); ctx.strokeStyle = 'rgba(120,120,160,0.18)'; ctx.lineWidth = size * 0.13; ctx.stroke(); });
    strokes.forEach(st => { pathOf(st); ctx.setLineDash([size * 0.02, size * 0.035]); ctx.strokeStyle = 'rgba(90,90,140,0.55)'; ctx.lineWidth = size * 0.012; ctx.stroke(); ctx.setLineDash([]); });
    // finger paint
    ctx.strokeStyle = color; ctx.lineWidth = size * 0.12;
    for (const line of painted) { ctx.beginPath(); line.forEach((p, i) => i ? ctx.lineTo(p.x, p.y) : ctx.moveTo(p.x, p.y)); ctx.stroke(); }
    // numbered start dots
    strokes.forEach((st, i) => {
      const [x, y] = map(st[0]);
      ctx.fillStyle = '#ff4f9a'; ctx.beginPath(); ctx.arc(x, y, size * 0.045, 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = '#fff'; ctx.font = `800 ${Math.round(size * 0.05)}px system-ui, sans-serif`; ctx.textAlign = 'center'; ctx.textBaseline = 'middle'; ctx.fillText(String(i + 1), x, y + 1);
    });
    // hint dot travelling along stroke 1 until the child starts
    if (!touched) {
      hintT = (hintT + 0.006) % 1;
      const st = strokes[0], segs = st.length - 1, f = hintT * segs, i = Math.min(segs - 1, Math.floor(f)), u = f - i;
      const a = map(st[i]), b = map(st[i + 1]);
      ctx.fillStyle = 'rgba(255,207,63,0.95)'; ctx.beginPath(); ctx.arc(a[0] + (b[0] - a[0]) * u, a[1] + (b[1] - a[1]) * u, size * 0.04, 0, Math.PI * 2); ctx.fill();
    }
    // progress bar
    const p = progress();
    ctx.fillStyle = 'rgba(255,255,255,0.7)'; roundRect(ox, oy + size + 10, size, 14, 7); ctx.fill();
    ctx.fillStyle = '#3fb950'; roundRect(ox, oy + size + 10, Math.max(14, size * Math.min(1, p / 0.85)), 14, 7); ctx.fill();
    raf = requestAnimationFrame(draw);
  }
  function roundRect(x, y, w, h, r) { ctx.beginPath(); ctx.moveTo(x + r, y); ctx.arcTo(x + w, y, x + w, y + h, r); ctx.arcTo(x + w, y + h, x, y + h, r); ctx.arcTo(x, y + h, x, y, r); ctx.arcTo(x, y, x + w, y, r); ctx.closePath(); }
  const progress = () => checkpoints.filter(c => c.hit).length / checkpoints.length;

  let lastNote = 0;
  function move(e) {
    if (!current || done) return;
    const r = canvas.getBoundingClientRect(), x = e.clientX - r.left, y = e.clientY - r.top;
    current.push({ x, y });
    const rad = size * 0.09;
    let newHit = false;
    for (const c of checkpoints) if (!c.hit && Math.hypot(c.x - x, c.y - y) < rad) { c.hit = true; newHit = true; }
    if (newHit && performance.now() - lastNote > 90) { lastNote = performance.now(); SFX.tap(72 + Math.round(progress() * 12)); }
    if (progress() >= 0.85) { done = true; checkpoints.forEach(c => c.hit = true); setTimeout(() => onDone(), 300); }
  }
  const down = e => { if (done) return; touched = true; canvas.setPointerCapture(e.pointerId); current = []; painted.push(current); move(e); };
  const up = () => { current = null; };
  canvas.addEventListener('pointerdown', down); canvas.addEventListener('pointermove', move); canvas.addEventListener('pointerup', up); canvas.addEventListener('pointercancel', up);
  const onResize = () => { layout(); painted = []; };
  window.addEventListener('resize', onResize);
  layout(); draw();
  return {
    clear() { painted = []; checkpoints.forEach(c => c.hit = false); done = false; },
    stop() { cancelAnimationFrame(raf); canvas.removeEventListener('pointerdown', down); canvas.removeEventListener('pointermove', move); canvas.removeEventListener('pointerup', up); canvas.removeEventListener('pointercancel', up); window.removeEventListener('resize', onResize); ctx.clearRect(0, 0, W, H); },
  };
}
