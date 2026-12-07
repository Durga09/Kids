// Original procedural 3D models: 26 alphabet objects, tube letters, reward star, scenery.
import { mesh, group, sphere, capsule, lathe, torus, cylinder, box, tube, extrude, starPoly, M4 } from './engine.js';
import { STROKES } from './data.js';

const S = () => sphere(22);
const leaf = (pos, rot, c = '#43b649', s = 1) => mesh(S(), c, { pos, rot, scl: [0.22 * s, 0.05 * s, 0.11 * s] });
const stem = (pos, h = 0.18, rot = [0, 0, 0.2]) => mesh(cylinder(0.035, 0.045, h, 10), '#7a4a26', { pos, rot });

// ---- tube letters ----
export function makeLetter(L, color, opts = {}) {
  const g = group({ name: 'letter-' + L });
  const r = opts.radius || 0.13;
  STROKES[L].forEach((st, i) => {
    const pts = st.map(([x, y]) => [x - 0.5, y - 0.5, 0]);
    g.add(mesh(tube(pts, r, 14, `${L}-${i}-${r}`), color));
  });
  // soft glossy highlight stripe in front
  g.pick = { radius: 0.75, center: [0, 0, 0] };
  return g;
}

export function makeStar(color = '#ffcf3f') {
  const g = group();
  g.add(mesh(extrude(starPoly(5, 1, 0.48), 0.35, 'star'), color));
  return g;
}

// ---- 26 objects ----
const B = {
  A() { const g = group();
    g.add(mesh(lathe([[0, -0.52], [0.22, -0.56], [0.48, -0.4], [0.6, -0.05], [0.56, 0.28], [0.38, 0.47], [0.14, 0.42], [0, 0.34]], 28), '#ff3b3b'));
    g.add(stem([0.02, 0.45, 0])); g.add(leaf([0.2, 0.52, 0], [0, 0.3, 0.5]));
    g.add(mesh(S(), '#ffffff', { pos: [-0.25, 0.18, 0.45], scl: [0.08, 0.12, 0.05], alpha: 0.55 }));
    return g; },
  B() { const g = group();
    g.add(mesh(S(), '#ffcf3f', { scl: 0.6, pattern: 2, color2: '#ff4f5e', patFreq: 3 }));
    g.add(mesh(S(), '#2e9bff', { pos: [0, 0.585, 0], scl: [0.15, 0.04, 0.15] }));
    return g; },
  C() { const g = group();
    g.add(mesh(S(), '#8a5a2b', { scl: [0.55, 0.62, 0.55] }));
    for (const [x, z] of [[-0.12, 0.05], [0.12, 0.05], [0, -0.13]]) g.add(mesh(S(), '#3e2512', { pos: [x, 0.59, z], scl: [0.07, 0.04, 0.07] }));
    const half = group({ pos: [0.62, -0.32, 0.25], rot: [0.5, 0, -0.3] });
    half.add(mesh(lathe([[0, -0.2], [0.22, -0.18], [0.3, 0], [0.3, 0], [0.24, 0.0], [0, -0.12]], 20), '#8a5a2b'));
    half.add(mesh(cylinder(0.26, 0.26, 0.02, 20), '#ffffff', { pos: [0, 0, 0] }));
    g.add(half); return g; },
  D() { const g = group({ rot: [0.5, 0, 0.15] });
    g.add(mesh(cylinder(0.62, 0.62, 0.16, 32), '#fff1d6'));
    g.add(mesh(torus(0.62, 0.07, Math.PI * 2, 36, 10), '#c0392b', { rot: [Math.PI / 2, 0, 0], pos: [0, 0.06, 0] }));
    g.add(mesh(torus(0.62, 0.05, Math.PI * 2, 36, 10), '#ffcf3f', { rot: [Math.PI / 2, 0, 0], pos: [0, -0.06, 0] }));
    g.add(mesh(capsule(0.035, 0.8), '#8a5a2b', { pos: [0.3, 0.35, 0.2], rot: [0.3, 0, -0.9] }));
    return g; },
  E() { const g = group();
    g.add(mesh(lathe([[0, -0.55], [0.3, -0.5], [0.45, -0.25], [0.45, 0.05], [0.36, 0.38], [0.18, 0.58], [0, 0.62]], 28), '#fff4e0'));
    for (let i = 0; i < 7; i++) { const a = i * 2.1, y = -0.3 + (i % 4) * 0.2; g.add(mesh(S(), '#e6c9a0', { pos: [Math.cos(a) * 0.42, y, Math.sin(a) * 0.42], scl: 0.03 })); }
    return g; },
  F() { const g = group({ rot: [0, -0.3, 0] });
    g.add(mesh(S(), '#ff8a2a', { scl: [0.62, 0.42, 0.25] }));
    g.add(mesh(S(), '#ffffff', { pos: [-0.15, 0, 0], scl: [0.08, 0.4, 0.26], alpha: 1 }));
    g.add(mesh(extrude([[0, 0], [0.45, 0.35], [0.38, 0], [0.45, -0.35]], 0.06, 'fishtail'), '#ff5a3c', { pos: [0.52, 0, 0] }));
    g.add(mesh(extrude([[0, 0], [0.3, 0.05], [0.2, 0.25]], 0.05, 'fin'), '#ff5a3c', { pos: [-0.05, 0.3, 0] }));
    g.add(mesh(S(), '#ffffff', { pos: [-0.38, 0.1, 0.18], scl: 0.09 }));
    g.add(mesh(S(), '#1d1d2b', { pos: [-0.41, 0.1, 0.24], scl: 0.05 }));
    g.add(mesh(torus(0.05, 0.015, Math.PI, 10, 6), '#c2185b', { pos: [-0.55, -0.08, 0.15], rot: [0, -0.8, Math.PI] }));
    return g; },
  G() { const g = group();
    const rows = [[3, 0.3], [4, 0.1], [3, -0.1], [2, -0.3], [1, -0.48]];
    rows.forEach(([n, y], ri) => { for (let i = 0; i < n; i++) { const x = (i - (n - 1) / 2) * 0.24; g.add(mesh(S(), ri % 2 ? '#7d4bd6' : '#9a66f0', { pos: [x, y, (i % 2) * 0.12 - 0.05], scl: 0.15 })); } });
    g.add(stem([0, 0.5, 0], 0.22, [0, 0, 0])); g.add(leaf([0.22, 0.52, 0], [0, 0, 0.3], '#3fa34d', 1.3));
    return g; },
  H() { const g = group({ rot: [0, -0.45, 0] });
    g.add(mesh(box(1, 0.7, 0.8), '#fff1d6', { pos: [0, -0.2, 0] }));
    g.add(mesh(lathe([[0.85, 0], [0, 0.55]], 4), '#e8433f', { pos: [0, 0.15, 0], rot: [0, Math.PI / 4, 0] }));
    g.add(mesh(box(0.24, 0.42, 0.04), '#8a5a2b', { pos: [0, -0.34, 0.41] }));
    g.add(mesh(S(), '#ffcf3f', { pos: [0.07, -0.34, 0.44], scl: 0.025 }));
    for (const x of [-0.32, 0.32]) g.add(mesh(box(0.2, 0.2, 0.04), '#7cc8ff', { pos: [x, -0.1, 0.41] }));
    g.add(mesh(box(0.12, 0.3, 0.12), '#a0522d', { pos: [0.28, 0.45, -0.1] }));
    return g; },
  I() { const g = group({ pos: [0, -0.1, 0] });
    g.add(mesh(lathe([[0, -0.65], [0.3, 0.05], [0.3, 0.05], [0, 0.05]], 24), '#e2a25a', { pattern: 3, color2: '#c98540', patFreq: 30 }));
    g.add(mesh(S(), '#ff9ecb', { pos: [0, 0.2, 0], scl: [0.34, 0.27, 0.34] }));
    g.add(mesh(S(), '#8be0c2', { pos: [0, 0.48, 0], scl: [0.28, 0.23, 0.28] }));
    g.add(mesh(S(), '#e8233f', { pos: [0, 0.75, 0], scl: 0.08 }));
    g.add(mesh(cylinder(0.01, 0.01, 0.15, 6), '#3e7b27', { pos: [0.04, 0.85, 0], rot: [0, 0, -0.4] }));
    return g; },
  J() { const g = group();
    const flower = (x, y, s, rz) => { const f = group({ pos: [x, y, 0], scl: s, rot: [0.3, 0, rz] });
      for (let i = 0; i < 5; i++) { const a = (i / 5) * Math.PI * 2; f.add(mesh(S(), '#ffffff', { pos: [Math.cos(a) * 0.22, Math.sin(a) * 0.22, 0], rot: [0, 0, a], scl: [0.24, 0.12, 0.05] })); }
      f.add(mesh(S(), '#ffd84d', { scl: [0.09, 0.09, 0.07], pos: [0, 0, 0.04] })); return f; };
    g.add(flower(0, 0.15, 1.2, 0)); g.add(flower(-0.45, -0.3, 0.7, 0.5));
    g.add(mesh(S(), '#ffffff', { pos: [0.4, -0.35, 0], scl: [0.08, 0.15, 0.08] }));
    g.add(mesh(tube([[0, -0.1, -0.05], [0.1, -0.6, -0.05], [0.4, -0.5, -0.05]], 0.03, 8, 'jstem'), '#3fa34d'));
    return g; },
  K() { const g = group({ rot: [0, 0, 0.15] });
    g.add(mesh(extrude([[0, 0.7], [0.45, 0.1], [0, -0.55], [-0.45, 0.1]], 0.05, 'kite'), '#ff7a45'));
    g.add(mesh(extrude([[0, 0.7], [0.45, 0.1], [0, 0.1]], 0.06, 'kite2'), '#ffcf3f'));
    g.add(mesh(extrude([[0, -0.55], [-0.45, 0.1], [0, 0.1]], 0.06, 'kite3'), '#2ec4b6'));
    const tail = []; for (let i = 0; i <= 10; i++) tail.push([Math.sin(i * 0.9) * 0.12, -0.55 - i * 0.07, 0]);
    g.add(mesh(tube(tail, 0.015, 6, 'kitetail'), '#555'));
    [2, 5, 8].forEach((i, k) => g.add(mesh(S(), ['#ff4f9a', '#8e6cf0', '#3fb950'][k], { pos: tail[i], scl: [0.07, 0.04, 0.04] })));
    return g; },
  L() { const g = group({ pos: [0, -0.2, 0] });
    g.add(mesh(lathe([[0, -0.15], [0.3, -0.13], [0.5, 0.05], [0.55, 0.12], [0.5, 0.12], [0.3, 0.0], [0, 0.0]], 28), '#c8642e', { pattern: 2, color2: '#a84f22', patFreq: 12 }));
    g.add(mesh(lathe([[0, 0], [0.11, 0.08], [0.1, 0.2], [0.05, 0.36], [0, 0.48]], 16), '#ffb21a', { pos: [0.3, 0.06, 0], emissive: 0.9, name: 'flame' }));
    g.add(mesh(lathe([[0, 0.02], [0.06, 0.08], [0.04, 0.18], [0, 0.28]], 12), '#fff3b0', { pos: [0.3, 0.06, 0.02], emissive: 1 }));
    g.add(mesh(S(), '#ffd34d', { pos: [0.3, 0.3, 0], scl: 0.32, alpha: 0.22, emissive: 1 }));
    return g; },
  M() { const g = group({ rot: [0, 0, 0.35] });
    g.add(mesh(S(), '#ffb300', { scl: [0.45, 0.62, 0.42] }));
    g.add(mesh(S(), '#ff7a1a', { pos: [0.08, -0.2, 0.06], scl: [0.38, 0.4, 0.37] }));
    g.add(stem([0, 0.62, 0])); g.add(leaf([-0.25, 0.68, 0], [0, 0, -0.4], '#3fa34d', 1.5));
    return g; },
  N() { const g = group({ pos: [0, -0.2, 0] });
    g.add(mesh(torus(0.48, 0.2, Math.PI * 2, 32, 12), '#a06a35', { rot: [Math.PI / 2, 0, 0], scl: [1, 1, 0.8], pattern: 2, color2: '#7d4f22', patFreq: 40 }));
    g.add(mesh(S(), '#8a5a2b', { pos: [0, -0.1, 0], scl: [0.5, 0.12, 0.5] }));
    for (const [x, z] of [[-0.15, 0.05], [0.15, 0.08], [0, -0.13]]) g.add(mesh(lathe([[0, -0.15], [0.12, -0.1], [0.13, 0.03], [0.07, 0.15], [0, 0.18]], 16), '#8fd8ff', { pos: [x, 0.07, z], rot: [0.2, 0, x] }));
    return g; },
  O() { const g = group();
    g.add(mesh(S(), '#ff8c1a', { scl: 0.58 }));
    for (let i = 0; i < 10; i++) { const a = i * 2.4, y = Math.sin(i * 1.7) * 0.35; const r = Math.sqrt(0.58 * 0.58 - y * y); g.add(mesh(S(), '#f07a0a', { pos: [Math.cos(a) * r, y, Math.sin(a) * r], scl: 0.02 })); }
    g.add(stem([0, 0.6, 0], 0.12)); g.add(leaf([0.2, 0.64, 0], [0, 0, 0.3], '#3fa34d', 1.2));
    return g; },
  P() { const g = group({ pos: [0, -0.1, 0] });
    g.add(mesh(lathe([[0, -0.5], [0.25, -0.5], [0.5, -0.25], [0.58, 0], [0.5, 0.25], [0.25, 0.4], [0.22, 0.48], [0.3, 0.55], [0.26, 0.58], [0.18, 0.5], [0, 0.45]], 28), '#c8642e'));
    g.add(mesh(torus(0.575, 0.025, Math.PI * 2, 36, 8), '#ffffff', { rot: [Math.PI / 2, 0, 0], pos: [0, 0.03, 0] }));
    g.add(mesh(torus(0.555, 0.02, Math.PI * 2, 36, 8), '#ffcf3f', { rot: [Math.PI / 2, 0, 0], pos: [0, -0.12, 0] }));
    for (let i = 0; i < 8; i++) { const a = (i / 8) * Math.PI * 2; g.add(mesh(S(), '#ffffff', { pos: [Math.cos(a) * 0.57, 0.15, Math.sin(a) * 0.57], scl: 0.035 })); }
    return g; },
  Q() { const g = group({ rot: [0.25, 0, 0] });
    g.add(mesh(cylinder(0.5, 0.48, 0.25, 32), '#ffc928', { pos: [0, -0.25, 0] }));
    for (let i = 0; i < 5; i++) { const a = (i / 5) * Math.PI * 2 + Math.PI / 2;
      g.add(mesh(lathe([[0.13, 0], [0, 0.42]], 12), '#ffc928', { pos: [Math.cos(a) * 0.43, -0.13, Math.sin(a) * 0.43] }));
      g.add(mesh(S(), ['#e8233f', '#2e9bff', '#3fb950', '#e8233f', '#8e6cf0'][i], { pos: [Math.cos(a) * 0.43, 0.32, Math.sin(a) * 0.43], scl: 0.07 })); }
    g.add(mesh(S(), '#e8233f', { pos: [0, -0.25, 0.5], scl: [0.09, 0.09, 0.04] }));
    g.add(mesh(torus(0.49, 0.03, Math.PI * 2, 36, 8), '#fff2a8', { rot: [Math.PI / 2, 0, 0], pos: [0, -0.37, 0] }));
    return g; },
  R() { const g = group({ pos: [0, -0.35, 0] });
    ['#ff4f5e', '#ff9f2e', '#ffd23f', '#4cc46a', '#2e9bff', '#5a4bd6', '#a65be8'].forEach((c, i) => g.add(mesh(torus(0.78 - i * 0.075, 0.04, Math.PI, 32, 8), c)));
    for (const x of [-0.72, 0.72]) for (const [dx, dy, s] of [[0, 0, 0.2], [0.15, 0.04, 0.16], [-0.15, 0.03, 0.15], [0.05, 0.13, 0.15]]) g.add(mesh(S(), '#ffffff', { pos: [x + dx, dy, 0], scl: s }));
    return g; },
  S() { const g = group();
    const rays = group({ name: 'spin' });
    for (let i = 0; i < 12; i++) { const a = (i / 12) * Math.PI * 2; rays.add(mesh(lathe([[0.1, 0], [0, 0.22]], 8), i % 2 ? '#ff9f2e' : '#ffcf3f', { pos: [Math.cos(a) * 0.5, Math.sin(a) * 0.5, 0], rot: [0, 0, a - Math.PI / 2], emissive: 0.5 })); }
    g.add(rays);
    g.add(mesh(S(), '#ffd23f', { scl: [0.46, 0.46, 0.38], emissive: 0.6 }));
    for (const sx of [-1, 1]) { g.add(mesh(S(), '#5a3a1a', { pos: [sx * 0.15, 0.08, 0.36], scl: [0.04, 0.06, 0.03] })); g.add(mesh(S(), '#ff8a65', { pos: [sx * 0.26, -0.06, 0.32], scl: [0.06, 0.04, 0.02] })); }
    g.add(mesh(torus(0.12, 0.022, Math.PI, 12, 6), '#c2185b', { pos: [0, -0.05, 0.37], rot: [0, 0, Math.PI] }));
    return g; },
  T() { const g = group({ pos: [0, -0.15, 0] });
    g.add(mesh(cylinder(0.11, 0.16, 0.7, 14), '#8a5a2b', { pos: [0, -0.3, 0] }));
    for (const [x, y, z, s] of [[0, 0.35, 0, 0.42], [-0.3, 0.2, 0.05, 0.3], [0.3, 0.22, 0, 0.32], [0, 0.65, 0, 0.3], [0.15, 0.25, 0.3, 0.25]]) g.add(mesh(S(), '#3fb950', { pos: [x, y, z], scl: s }));
    for (const [x, y, z] of [[-0.2, 0.4, 0.35], [0.25, 0.5, 0.25], [0.05, 0.15, 0.48], [-0.4, 0.15, 0.2]]) g.add(mesh(S(), '#ff4f5e', { pos: [x, y, z], scl: 0.06 }));
    return g; },
  U() { const g = group({ rot: [0, 0, 0.12] });
    g.add(mesh(lathe([[0.7, 0], [0.6, 0.18], [0.4, 0.33], [0.15, 0.4], [0, 0.42]], 24), '#5a7dff', { pos: [0, 0.15, 0], pattern: 2, color2: '#ffcf3f', patFreq: 4 }));
    g.add(mesh(S(), '#ff4f5e', { pos: [0, 0.6, 0], scl: 0.05 }));
    g.add(mesh(cylinder(0.025, 0.025, 0.85, 8), '#555a6e', { pos: [0, -0.2, 0] }));
    g.add(mesh(torus(0.1, 0.035, Math.PI, 12, 8), '#ff4f5e', { pos: [-0.1, -0.62, 0], rot: [0, 0, Math.PI] }));
    return g; },
  V() { const g = group({ rot: [0, 0, -0.5], scl: 0.95 });
    g.add(mesh(S(), '#b06a2a', { pos: [0, -0.55, 0], scl: [0.38, 0.36, 0.34] }));
    g.add(mesh(cylinder(0.12, 0.14, 1.2, 14), '#8a4f1e', { pos: [0, 0.15, 0] }));
    g.add(mesh(S(), '#b06a2a', { pos: [0, 0.45, -0.18], scl: 0.2 }));
    g.add(mesh(lathe([[0.1, 0], [0.07, 0.2], [0.03, 0.3], [0, 0.32]], 12), '#ffc928', { pos: [0, 0.75, 0], rot: [-0.4, 0, 0] }));
    for (let i = 0; i < 6; i++) g.add(mesh(box(0.08, 0.02, 0.06), '#ffe08a', { pos: [0, -0.2 + i * 0.13, 0.13] }));
    for (const x of [-0.04, 0, 0.04]) g.add(mesh(cylinder(0.005, 0.005, 1.25, 4), '#fff4cc', { pos: [x, 0.05, 0.17] }));
    g.add(mesh(torus(0.39, 0.02, Math.PI * 2, 32, 6), '#ffc928', { pos: [0, -0.55, 0], rot: [Math.PI / 2, 0, 0] }));
    return g; },
  W() { const g = group();
    g.add(mesh(S(), '#2f9e44', { pos: [-0.2, -0.05, -0.15], scl: [0.55, 0.45, 0.45], pattern: 2, color2: '#1f6f2d', patFreq: 7 }));
    const slice = group({ pos: [0.35, -0.15, 0.35], rot: [0, -0.4, 0] });
    const semi = r => { const p = [[r, 0]]; for (let i = 0; i <= 16; i++) { const a = Math.PI + (i / 16) * Math.PI; p.push([Math.cos(a) * r, Math.sin(a) * r]); } return p; };
    slice.add(mesh(extrude(semi(0.47).map(([x, y]) => [x, -y]), 0.14, 'wm-red'), '#ff4757'));
    slice.add(mesh(extrude(semi(0.52).map(([x, y]) => [x, -y]), 0.12, 'wm-rind'), '#2f9e44'));
    slice.add(mesh(extrude(semi(0.49).map(([x, y]) => [x, -y]), 0.13, 'wm-white'), '#eaffd6'));
    for (const [x, y] of [[-0.2, 0.12], [0, 0.22], [0.2, 0.12], [-0.1, 0.32], [0.1, 0.32]]) slice.add(mesh(S(), '#1d1d2b', { pos: [x, y, 0.075], scl: [0.025, 0.04, 0.01] }));
    g.add(slice); return g; },
  X() { const g = group({ rot: [0.55, 0, 0] });
    for (const z of [-0.18, 0.18]) g.add(mesh(box(1.3, 0.06, 0.06), '#8a5a2b', { pos: [0, -0.05, z], rot: [0, z > 0 ? 0.12 : -0.12, 0] }));
    ['#ff4f5e', '#ff9f2e', '#ffd23f', '#4cc46a', '#2e9bff', '#8e6cf0'].forEach((c, i) => {
      const len = 0.62 - i * 0.055; g.add(mesh(box(0.15, 0.06, len), c, { pos: [-0.5 + i * 0.2, 0.02, 0] }));
      g.add(mesh(S(), '#dddddd', { pos: [-0.5 + i * 0.2, 0.06, len / 2 - 0.06], scl: 0.02 }));
    });
    for (const [x, rz] of [[0.2, 0.5], [0.45, 0.2]]) { const m = group({ pos: [x, 0.35, 0.25], rot: [0.4, rz, 0] }); m.add(mesh(cylinder(0.02, 0.02, 0.6, 8), '#d9a066')); m.add(mesh(S(), '#ff4f9a', { pos: [0, 0.32, 0], scl: 0.07 })); g.add(m); }
    return g; },
  Y() { const g = group();
    const y = group({ pos: [0, -0.25, 0], name: 'yo' });
    for (const z of [-0.12, 0.12]) { y.add(mesh(cylinder(0.4, 0.4, 0.14, 32), '#ff5a5f', { pos: [0, 0, z], rot: [Math.PI / 2, 0, 0] })); y.add(mesh(torus(0.4, 0.05, Math.PI * 2, 32, 8), '#ffcf3f', { pos: [0, 0, z * 1.6] })); y.add(mesh(S(), '#ffffff', { pos: [0, 0, z * 1.7], scl: [0.12, 0.12, 0.03] })); }
    y.add(mesh(cylinder(0.07, 0.07, 0.16, 12), '#555', { rot: [Math.PI / 2, 0, 0] }));
    g.add(y);
    g.add(mesh(cylinder(0.01, 0.01, 0.7, 6), '#444', { pos: [0, 0.32, 0] }));
    g.add(mesh(torus(0.06, 0.015, Math.PI * 2, 12, 6), '#444', { pos: [0, 0.72, 0] }));
    return g; },
  Z() { const g = group({ rot: [0, -0.6, 0], scl: 0.85, pos: [0, -0.15, 0] });
    const W = '#f7f7f7', K = '#24243a';
    g.add(mesh(capsule(0.32, 0.55), W, { rot: [0, 0, Math.PI / 2], pattern: 1, color2: K, patFreq: 3, scl: [1, 1, 0.9] }));
    for (const [x, z] of [[-0.35, 0.15], [0.35, 0.15], [-0.35, -0.15], [0.35, -0.15]]) { g.add(mesh(cylinder(0.08, 0.07, 0.6, 10), W, { pos: [x, -0.45, z], pattern: 3, color2: K, patFreq: 40 })); g.add(mesh(cylinder(0.08, 0.08, 0.06, 10), K, { pos: [x, -0.76, z] })); }
    g.add(mesh(cylinder(0.14, 0.2, 0.55, 12), W, { pos: [-0.55, 0.38, 0], rot: [0, 0, 0.6], pattern: 3, color2: K, patFreq: 35 }));
    const head = group({ pos: [-0.78, 0.68, 0], rot: [0, 0, 0.3] });
    head.add(mesh(capsule(0.17, 0.25), W, { rot: [0, 0, 1.2], pattern: 1, color2: K, patFreq: 30 }));
    head.add(mesh(S(), '#4a4a5a', { pos: [-0.27, -0.12, 0], scl: [0.14, 0.13, 0.14] }));
    for (const z of [-0.12, 0.12]) { head.add(mesh(S(), K, { pos: [-0.02, 0.06, z * 1.2], scl: [0.05, 0.06, 0.03] })); head.add(mesh(lathe([[0.06, 0], [0, 0.2]], 10), W, { pos: [0.12, 0.18, z], rot: [z, 0, -0.4] })); }
    g.add(head);
    for (let i = 0; i < 6; i++) g.add(mesh(box(0.06, 0.1, 0.05), K, { pos: [-0.35 - i * 0.08, 0.45 + i * 0.08, 0], rot: [0, 0, 0.6] }));
    g.add(mesh(tube([[0.6, 0.1, 0], [0.75, -0.05, 0], [0.8, -0.3, 0]], 0.03, 6, 'ztail'), K));
    g.add(mesh(S(), K, { pos: [0.8, -0.36, 0], scl: [0.06, 0.1, 0.06] }));
    return g; },
};

export function makeObject(L) {
  const g = B[L](); const wrap = group({ name: 'obj-' + L }); wrap.add(g);
  wrap.pick = { radius: 0.75 };
  return wrap;
}

// ---- scenery ----
export function makeIsland() {
  const g = group();
  g.add(mesh(sphere(40), '#7ed36a', { pos: [0, -6, -2], scl: [9, 6, 7], spec: 0 }));
  g.add(mesh(sphere(30), '#5fbf5a', { pos: [-5, -3.2, -7], scl: [5, 4, 3], spec: 0 }));
  g.add(mesh(sphere(30), '#68c75e', { pos: [5.5, -3.5, -8], scl: [6, 4.4, 3], spec: 0 }));
  // path
  g.add(mesh(cylinder(1, 1, 0.02, 32), '#ffe6a8', { pos: [0, 0.005, 0.8], scl: [1.6, 1, 1.0] }));
  // flowers
  const fc = ['#ff4f9a', '#ffcf3f', '#ffffff', '#8e6cf0', '#ff7a45'];
  for (let i = 0; i < 14; i++) {
    const a = i * 2.39, r = 2.2 + (i % 4) * 0.55, x = Math.cos(a) * r, z = Math.sin(a) * r * 0.6 - 0.5;
    const f = group({ pos: [x, 0, z] });
    f.add(mesh(cylinder(0.015, 0.015, 0.25, 6), '#3e8e3a', { pos: [0, 0.12, 0] }));
    for (let k = 0; k < 5; k++) { const b = (k / 5) * Math.PI * 2; f.add(mesh(sphere(10), fc[i % fc.length], { pos: [Math.cos(b) * 0.07, 0.27, Math.sin(b) * 0.07], scl: 0.06 })); }
    f.add(mesh(sphere(10), '#ffd23f', { pos: [0, 0.28, 0], scl: 0.045 }));
    g.add(f);
  }
  // trees in the back
  for (const [x, z, s] of [[-3.3, -3, 1.2], [3.6, -3.4, 1.4], [-1.8, -5, 1], [2, -5.5, 1.1]]) {
    const t = group({ pos: [x, 0, z], scl: s });
    t.add(mesh(cylinder(0.12, 0.18, 1.2, 10), '#8a5a2b', { pos: [0, 0.6, 0] }));
    t.add(mesh(sphere(18), '#43b649', { pos: [0, 1.5, 0], scl: [0.75, 0.7, 0.75] }));
    t.add(mesh(sphere(18), '#4fc456', { pos: [0.3, 1.9, 0.1], scl: 0.45 }));
    g.add(t);
  }
  return g;
}

export function makeCloud(s = 1) {
  const g = group({ scl: s });
  for (const [x, y, r] of [[0, 0, 0.5], [0.5, -0.1, 0.38], [-0.5, -0.1, 0.38], [0.2, 0.25, 0.35], [-0.25, 0.2, 0.3]]) g.add(mesh(sphere(16), '#ffffff', { pos: [x, y, 0], scl: [r, r * 0.85, r * 0.8] }));
  return g;
}

export function makeBlobShadow(r = 0.5) { return mesh(cylinder(1, 1, 0.01, 24), '#1d3b1a', { scl: [r, 1, r * 0.8], alpha: 0.18, pos: [0, 0.01, 0] }); }
