// Original synthesized music + sound effects (Web Audio, no recordings).
// Each letter's song is composed from a seed in Mohanam (a pentatonic raga),
// played on flute / veena-style pluck / marimba with mridangam-like drums,
// manjira bells and a soft tanpura-like drone.

let ctx = null, master, musicBus, sfxBus, noiseBuf;
const settings = { music: true, sfx: true };

export function audioReady() {
  if (!ctx) {
    const AC = window.AudioContext || window.webkitAudioContext; if (!AC) return null;
    ctx = new AC();
    master = ctx.createGain(); master.gain.value = 0.9; master.connect(ctx.destination);
    const comp = ctx.createDynamicsCompressor(); comp.connect(master);
    musicBus = ctx.createGain(); musicBus.gain.value = 0.75; musicBus.connect(comp);
    sfxBus = ctx.createGain(); sfxBus.gain.value = 0.8; sfxBus.connect(comp);
    noiseBuf = ctx.createBuffer(1, ctx.sampleRate * 0.5, ctx.sampleRate);
    const d = noiseBuf.getChannelData(0); for (let i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1;
  }
  if (ctx.state === 'suspended') ctx.resume();
  return ctx;
}
export const setAudio = (k, v) => { settings[k] = v; if (k === 'music' && musicBus) musicBus.gain.value = v ? 0.75 : 0; if (k === 'sfx' && sfxBus) sfxBus.gain.value = v ? 0.8 : 0; };
const mtof = m => 440 * Math.pow(2, (m - 69) / 12);

// ---------- instruments ----------
function env(g, t, a, peak, dur, rel = 0.1) {
  g.gain.setValueAtTime(0.0001, t); g.gain.exponentialRampToValueAtTime(peak, t + a);
  g.gain.setValueAtTime(peak, t + Math.max(a, dur - rel)); g.gain.exponentialRampToValueAtTime(0.0001, t + dur + rel);
}
function flute(t, f, dur, out, vol = 0.18) {
  const o = ctx.createOscillator(), o2 = ctx.createOscillator(), g = ctx.createGain(), lfo = ctx.createOscillator(), lg = ctx.createGain();
  o.type = 'sine'; o2.type = 'triangle'; o.frequency.value = f; o2.frequency.value = f * 2;
  lfo.frequency.value = 5.5; lg.gain.setValueAtTime(0, t); lg.gain.linearRampToValueAtTime(f * 0.012, t + Math.min(0.3, dur));
  lfo.connect(lg); lg.connect(o.frequency); lg.connect(o2.frequency);
  const g2 = ctx.createGain(); g2.gain.value = 0.18; o2.connect(g2); g2.connect(g); o.connect(g); g.connect(out);
  env(g, t, 0.05, vol, dur * 0.95, 0.08);
  [o, o2, lfo].forEach(x => { x.start(t); x.stop(t + dur + 0.25); });
}
const pluckCache = new Map();
function pluckBuffer(f) {
  const key = Math.round(f); if (pluckCache.has(key)) return pluckCache.get(key);
  const sr = ctx.sampleRate, len = Math.floor(sr * 1.6), buf = ctx.createBuffer(1, len, sr), d = buf.getChannelData(0);
  const N = Math.max(2, Math.round(sr / f)), ring = new Float32Array(N);
  for (let i = 0; i < N; i++) ring[i] = Math.random() * 2 - 1;
  let p = 0;
  for (let i = 0; i < len; i++) { const nx = (p + 1) % N; const v = 0.4985 * (ring[p] + ring[nx]); d[i] = ring[p]; ring[p] = v; p = nx; }
  pluckCache.set(key, buf); return buf;
}
function pluck(t, f, dur, out, vol = 0.35) {
  const s = ctx.createBufferSource(), g = ctx.createGain(), bp = ctx.createBiquadFilter();
  s.buffer = pluckBuffer(f); bp.type = 'peaking'; bp.frequency.value = 1800; bp.gain.value = 5;
  // small pitch "gamaka" slide on longer notes, like a veena
  if (dur > 0.5) { s.playbackRate.setValueAtTime(1, t + dur * 0.5); s.playbackRate.linearRampToValueAtTime(1.06, t + dur * 0.65); s.playbackRate.linearRampToValueAtTime(1, t + dur * 0.8); }
  g.gain.setValueAtTime(vol, t); g.gain.exponentialRampToValueAtTime(0.0001, t + Math.min(1.5, dur + 0.6));
  s.connect(bp); bp.connect(g); g.connect(out); s.start(t); s.stop(t + 1.6);
}
function marimba(t, f, dur, out, vol = 0.22) {
  for (const [mul, v, dec] of [[1, 1, 0.9], [4, 0.25, 0.15], [10, 0.06, 0.05]]) {
    const o = ctx.createOscillator(), g = ctx.createGain(); o.frequency.value = f * mul; o.type = 'sine';
    g.gain.setValueAtTime(0.0001, t); g.gain.exponentialRampToValueAtTime(vol * v, t + 0.005); g.gain.exponentialRampToValueAtTime(0.0001, t + Math.min(dur + 0.3, dec + 0.2));
    o.connect(g); g.connect(out); o.start(t); o.stop(t + 1.2);
  }
}
function dhum(t, out, vol = 0.5) {
  const o = ctx.createOscillator(), g = ctx.createGain();
  o.frequency.setValueAtTime(150, t); o.frequency.exponentialRampToValueAtTime(58, t + 0.18);
  g.gain.setValueAtTime(vol, t); g.gain.exponentialRampToValueAtTime(0.0001, t + 0.35);
  o.connect(g); g.connect(out); o.start(t); o.stop(t + 0.4);
}
function ta(t, out, vol = 0.25, freq = 2600) {
  const s = ctx.createBufferSource(), f = ctx.createBiquadFilter(), g = ctx.createGain();
  s.buffer = noiseBuf; f.type = 'bandpass'; f.frequency.value = freq; f.Q.value = 2.5;
  g.gain.setValueAtTime(vol, t); g.gain.exponentialRampToValueAtTime(0.0001, t + 0.07);
  s.connect(f); f.connect(g); g.connect(out); s.start(t); s.stop(t + 0.1);
  const o = ctx.createOscillator(), g2 = ctx.createGain(); o.frequency.value = 420; g2.gain.setValueAtTime(vol * 0.5, t); g2.gain.exponentialRampToValueAtTime(0.0001, t + 0.06); o.connect(g2); g2.connect(out); o.start(t); o.stop(t + 0.08);
}
function manjira(t, out, vol = 0.05) {
  for (const f of [2793, 4186, 5274]) { const o = ctx.createOscillator(), g = ctx.createGain(); o.frequency.value = f; g.gain.setValueAtTime(vol, t); g.gain.exponentialRampToValueAtTime(0.0001, t + 0.6); o.connect(g); g.connect(out); o.start(t); o.stop(t + 0.65); }
}
function drone(t, root, dur, out) {
  const nodes = [];
  for (const [m, v] of [[root - 12, 0.05], [root - 5, 0.035], [root, 0.025]]) {
    const o = ctx.createOscillator(), g = ctx.createGain(), lp = ctx.createBiquadFilter();
    o.type = 'sawtooth'; o.frequency.value = mtof(m); lp.type = 'lowpass'; lp.frequency.value = 900;
    g.gain.setValueAtTime(0.0001, t); g.gain.exponentialRampToValueAtTime(v, t + 0.6); g.gain.setValueAtTime(v, t + dur - 0.6); g.gain.exponentialRampToValueAtTime(0.0001, t + dur);
    o.connect(lp); lp.connect(g); g.connect(out); o.start(t); o.stop(t + dur + 0.1); nodes.push(o);
  }
  return nodes;
}

// ---------- composition ----------
function rng(seed) { return () => { seed |= 0; seed = (seed + 0x6d2b79f5) | 0; let t = Math.imul(seed ^ (seed >>> 15), 1 | seed); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; }; }
const MOHANAM = [0, 2, 4, 7, 9];
const RHYTHMS = [[1, 1, 1, 1], [1, 1, 2], [0.5, 0.5, 1, 1, 1], [1, 0.5, 0.5, 2], [2, 1, 1], [0.5, 0.5, 0.5, 0.5, 2], [1.5, 0.5, 1, 1]];
const INSTR = ['flute', 'veena', 'marimba'];

export function composeSong(index) {
  const r = rng(index * 7919 + 13);
  const root = [60, 62, 64, 65, 67][index % 5];
  const bpm = 100 + (index % 4) * 6;
  const instrument = INSTR[index % 3];
  const deg = s => root + MOHANAM[((s % 5) + 5) % 5] + 12 * Math.floor(s / 5);
  const bar = (start, end, lo = 1, hi = 8) => {
    const rh = RHYTHMS[Math.floor(r() * RHYTHMS.length)], notes = []; let s = start;
    rh.forEach((d, i) => {
      if (i === rh.length - 1 && end != null) s = end;
      else if (i > 0) { s += [-2, -1, -1, 1, 1, 2, 0][Math.floor(r() * 7)]; s = Math.max(lo, Math.min(hi, s)); }
      notes.push({ d, s });
    });
    return notes;
  };
  const a1 = bar(2 + Math.floor(r() * 3)), a2 = bar(a1[a1.length - 1].s, 3);
  const b1 = bar(5 + Math.floor(r() * 2), null, 3, 9), b2 = bar(b1[b1.length - 1].s, 4, 2, 9);
  const c2 = bar(a1[a1.length - 1].s, 5);
  const lines = [[a1, a2], [a1, bar(a1[a1.length - 1].s, 2)], [b1, b2], [a1, c2]];
  const melody = []; let beat = 4; // 1 bar intro
  lines.forEach(([x, y]) => { for (const b of [x, y]) { b.forEach(n => { melody.push({ beat, dur: n.d, midi: deg(n.s) }); beat += n.d; }); } });
  return { root, bpm, instrument, melody, intro: 4, lineBeats: 8, lines: 4, total: beat + 3 };
}

// ---------- song player with pause / resume / replay ----------
export const Player = {
  song: null, playing: false, startTime: 0, startBeat: 0, nextBeat: 0, timer: null, droneNodes: [], onEnd: null,
  load(index) { this.stop(); this.song = composeSong(index); this.startBeat = 0; },
  get spb() { return 60 / this.song.bpm; },
  beat() { if (!this.song) return 0; if (!this.playing) return this.startBeat; return this.startBeat + (ctx.currentTime - this.startTime) / this.spb; },
  play() {
    if (!this.song || !audioReady()) return;
    if (this.startBeat >= this.song.total) this.startBeat = 0;
    this.playing = true; this.startTime = ctx.currentTime + 0.05; this.nextBeat = this.startBeat;
    const remain = (this.song.total - this.startBeat) * this.spb;
    this.droneNodes = drone(this.startTime, this.song.root, remain, musicBus);
    this.timer = setInterval(() => this.tick(), 30); this.tick();
  },
  pause() { if (!this.playing) return; this.startBeat = this.beat(); this.halt(); },
  stop() { this.halt(); this.startBeat = 0; },
  replay() { this.stop(); this.play(); },
  halt() {
    this.playing = false; clearInterval(this.timer); this.timer = null;
    const now = ctx ? ctx.currentTime : 0;
    this.droneNodes.forEach(o => { try { o.stop(now + 0.05); } catch (e) { /* already stopped */ } }); this.droneNodes = [];
  },
  tick() {
    const s = this.song, ahead = this.beat() + 0.2 / this.spb;
    while (this.nextBeat < ahead && this.nextBeat < s.total) {
      const b = this.nextBeat, t = this.startTime + (b - this.startBeat) * this.spb;
      // drums: mridangam-like pattern
      const inBar = b % 4;
      if (inBar === 0 || inBar === 2.5) dhum(t, musicBus, 0.45);
      if (inBar === 1 || inBar === 3 || inBar === 1.5) ta(t, musicBus, 0.16);
      if (Number.isInteger(b) && b % 2 === 0) manjira(t, musicBus);
      for (const n of s.melody) if (n.beat === b) {
        const f = mtof(n.midi), d = n.dur * this.spb;
        if (s.instrument === 'flute') flute(t, f, d, musicBus); else if (s.instrument === 'veena') pluck(t, f / 2 * 2, d, musicBus); else marimba(t, f, d, musicBus);
        if (s.instrument !== 'marimba' && n.dur >= 2) marimba(t, f * 2, 0.3, musicBus, 0.05);
      }
      this.nextBeat += 0.5;
    }
    if (this.beat() >= s.total) { this.halt(); this.startBeat = s.total; this.onEnd && this.onEnd(); }
  },
};

// ---------- sound effects ----------
export const SFX = {
  tap(midi = 72) { if (!audioReady()) return; marimba(ctx.currentTime, mtof(midi), 0.3, sfxBus, 0.3); },
  pop() { if (!audioReady()) return; const t = ctx.currentTime, o = ctx.createOscillator(), g = ctx.createGain(); o.frequency.setValueAtTime(400, t); o.frequency.exponentialRampToValueAtTime(1200, t + 0.08); g.gain.setValueAtTime(0.3, t); g.gain.exponentialRampToValueAtTime(0.0001, t + 0.12); o.connect(g); g.connect(sfxBus); o.start(t); o.stop(t + 0.15); },
  correct() { if (!audioReady()) return; const t = ctx.currentTime; [72, 76, 79, 84].forEach((m, i) => marimba(t + i * 0.09, mtof(m), 0.4, sfxBus, 0.3)); },
  wrong() { if (!audioReady()) return; const t = ctx.currentTime, o = ctx.createOscillator(), g = ctx.createGain(); o.type = 'triangle'; o.frequency.setValueAtTime(330, t); o.frequency.exponentialRampToValueAtTime(180, t + 0.3); g.gain.setValueAtTime(0.25, t); g.gain.exponentialRampToValueAtTime(0.0001, t + 0.35); o.connect(g); g.connect(sfxBus); o.start(t); o.stop(t + 0.4); },
  sparkle() { if (!audioReady()) return; const t = ctx.currentTime; for (let i = 0; i < 6; i++) marimba(t + i * 0.05, mtof(84 + [0, 4, 7, 12, 16, 19][i]), 0.2, sfxBus, 0.12); },
  cheer() {
    if (!audioReady()) return; const t = ctx.currentTime;
    [67, 72, 76, 79, 84, 88].forEach((m, i) => { marimba(t + i * 0.07, mtof(m), 0.5, sfxBus, 0.25); });
    for (let i = 0; i < 8; i++) ta(t + 0.45 + i * 0.12 + Math.random() * 0.03, sfxBus, 0.25, 1800 + Math.random() * 800);
    dhum(t + 0.45, sfxBus, 0.5); dhum(t + 0.93, sfxBus, 0.5);
  },
  giggle() { if (!audioReady()) return; const t = ctx.currentTime; for (let i = 0; i < 5; i++) { const o = ctx.createOscillator(), g = ctx.createGain(); o.frequency.setValueAtTime(900 - i * 60, t + i * 0.09); o.frequency.exponentialRampToValueAtTime(600 - i * 50, t + i * 0.09 + 0.07); g.gain.setValueAtTime(0.0001, t + i * 0.09); g.gain.exponentialRampToValueAtTime(0.15, t + i * 0.09 + 0.01); g.gain.exponentialRampToValueAtTime(0.0001, t + i * 0.09 + 0.08); o.connect(g); g.connect(sfxBus); o.start(t + i * 0.09); o.stop(t + i * 0.09 + 0.1); } },
  trumpet() { if (!audioReady()) return; const t = ctx.currentTime, o = ctx.createOscillator(), g = ctx.createGain(), lp = ctx.createBiquadFilter(); o.type = 'sawtooth'; o.frequency.setValueAtTime(220, t); o.frequency.linearRampToValueAtTime(330, t + 0.15); o.frequency.linearRampToValueAtTime(300, t + 0.4); lp.type = 'lowpass'; lp.frequency.value = 1400; g.gain.setValueAtTime(0.0001, t); g.gain.exponentialRampToValueAtTime(0.2, t + 0.05); g.gain.exponentialRampToValueAtTime(0.0001, t + 0.5); o.connect(lp); lp.connect(g); g.connect(sfxBus); o.start(t); o.stop(t + 0.55); },
  letterNote(i) { this.tap(60 + MOHANAM[i % 5] + 12 * Math.floor((i % 10) / 5) + 12); },
};
