// 3D stage: one renderer, layouts for home / lesson / activities.
import { Renderer, group, M4 } from './engine.js';
import { makeSitara, makeAkash, makePikku } from './characters.js';
import { makeLetter, makeObject, makeStar, makeIsland, makeCloud, makeBlobShadow } from './objects.js';
import { LETTERS } from './data.js';

const lerp = (a, b, t) => a + (b - a) * t;
const ease = t => 1 - Math.pow(1 - t, 3);

export class Stage {
  constructor(canvas) {
    this.r = new Renderer(canvas);
    this.root = group(); this.world = group(); this.layer = group(); this.root.add(this.world, this.layer);
    this.world.add(makeIsland());
    this.clouds = [[-3, 5.5, -6, 1.3], [2.8, 6.2, -7, 1.6], [0.5, 7.2, -9, 1.2], [-4.5, 3.8, -9, 1]].map(([x, y, z, s]) => { const c = makeCloud(s); c.pos = [x, y, z]; this.world.add(c); return c; });
    this.sitara = makeSitara(); this.akash = makeAkash(); this.pikku = makePikku();
    this.chars = [this.sitara, this.akash, this.pikku];
    this.chars.forEach(c => { c.root.add(makeBlobShadow(0.55)); c.root.pick = { radius: 0.9, center: [0, 1.2, 0] }; this.world.add(c.root); });
    this.pikku.root.pick = { radius: 0.8, center: [0, 0.8, 0.2] };
    this.items = []; // animated layer items {node, kind, base, ...}
    this.cam = { pos: [0, 2.4, 9], target: [0, 1.8, 0] }; this.camGoal = { ...this.cam };
    this.beat = null; this.t = 0; this.onPick = null; this.paused = false;
    canvas.addEventListener('pointerdown', e => {
      const hit = this.r.pickAt(this.root, e.clientX, e.clientY);
      if (hit && this.onPick) this.onPick(hit, e);
    });
    let last = performance.now();
    const loop = now => {
      const dt = Math.min(0.05, (now - last) / 1000); last = now;
      if (!this.paused && !document.hidden) { this.update(dt); this.r.render(this.root); }
      requestAnimationFrame(loop);
    };
    requestAnimationFrame(loop);
  }

  placeChars(layout) {
    // layout: { sitara:[x,y,z,ry,scale], ... } ; null hides
    for (const [k, c] of Object.entries({ sitara: this.sitara, akash: this.akash, pikku: this.pikku })) {
      const p = layout[k]; c.root.visible = !!p; if (!p) continue;
      c.goal = p; if (!c.placed) { c.root.pos = [p[0], p[1], p[2]]; c.root.rot[1] = p[3]; c.root.scl = [p[4], p[4], p[4]]; c.placed = true; }
    }
  }
  setCamera(pos, target, instant = false) { this.camGoal = { pos, target }; if (instant) this.cam = { pos: [...pos], target: [...target] }; }
  clearLayer() { this.layer.clear(); this.items = []; }
  addItem(node, o = {}) {
    node.pos = [...(o.pos || [0, 0, 0])];
    const it = { node, base: [...node.pos], scale: o.scale || 1, born: this.t, spinSpeed: o.spin ?? 0, bob: o.bob ?? 0.08, kind: o.kind || 'item', data: o.data, wiggle: 0, shake: 0, pop: 0, hidden: false };
    node.scl = [0.001, 0.001, 0.001]; node.item = it;
    this.layer.add(node); this.items.push(it); return it;
  }
  removeItem(it) { this.layer.remove(it.node); this.items = this.items.filter(x => x !== it); }

  // ----- layouts -----
  showHome() {
    this.clearLayer();
    this.placeChars({ sitara: [-1.35, 0, 1.2, 0.35, 1], akash: [1.35, 0, 1.2, -0.35, 1], pikku: [0, 0, 2.2, 0, 0.9] });
    this.setCamera([0, 3.2, 8.8], [0, 2.1, 0]);
    ['A', 'B', 'C'].forEach((L, i) => this.addItem(makeLetter(L, ['#ff5d5d', '#ffb700', '#2ec4b6'][i]), { pos: [(i - 1) * 1.3, 4.1 + (i === 1 ? 0.3 : 0), -0.5], scale: 0.95, bob: 0.15, kind: 'letter', data: { L } }));
  }
  showLesson(i) {
    this.clearLayer();
    const d = LETTERS[i];
    this.placeChars({ sitara: [-1.35, 0, 1.6, 0.45, 0.78], akash: [1.35, 0, 1.6, -0.45, 0.78], pikku: [0.55, 0, 2.6, -0.2, 0.6] });
    this.setCamera([0, 2.6, 11.6], [0, -0.95, 0]);
    this.letter = this.addItem(makeLetter(d.L, d.color, { radius: 0.14 }), { pos: [-0.5, 3.55, 0.3], scale: 1.6, bob: 0.1, kind: 'letter', data: { L: d.L, i } });
    this.object = this.addItem(makeObject(d.L), { pos: [1.1, 2.75, 0.9], scale: 0.95, bob: 0.08, kind: 'object', data: { L: d.L, i } });
  }
  showChoices(nodes, o = {}) {
    this.clearLayer();
    this.placeChars({ sitara: [-1.5, 0, 1.4, 0.4, 0.7], akash: [1.5, 0, 1.4, -0.4, 0.7], pikku: null });
    this.placeChars({ sitara: [-1.25, 0, 1.0, 0.4, 0.75], akash: [1.25, 0, 1.0, -0.4, 0.75], pikku: [0, 0, 2.0, 0, 0.6] });
    this.setCamera([0, 3.2, 9.6], [0, 2.0, 0]);
    const n = nodes.length, its = [];
    const y = o.header ? 2.35 : 3.4;
    if (o.header) its.push(this.addItem(o.header.node, { pos: [0, 3.95, 0], scale: o.header.scale || 1, bob: 0.06, kind: 'header' }));
    nodes.forEach((nd, k) => its.push(this.addItem(nd.node, { pos: [(k - (n - 1) / 2) * 1.4, y, 0.6], scale: nd.scale || 0.85, bob: 0.1, kind: 'choice', data: nd.data })));
    return its;
  }
  showSingle(node, scale = 1.4, kind = 'object') {
    this.clearLayer();
    this.placeChars({ sitara: [-1.5, 0, 1.4, 0.4, 0.7], akash: [1.5, 0, 1.4, -0.4, 0.7], pikku: [0, 0, 2.4, 0, 0.55] });
    this.setCamera([0, 2.6, 11.6], [0, -0.95, 0]);
    return this.addItem(node, { pos: [0, 2.5, 0.4], scale, bob: 0.1, kind });
  }
  showCharsOnly() { this.clearLayer(); this.placeChars({ sitara: [-1.5, 0, 1.4, 0.4, 0.7], akash: [1.5, 0, 1.4, -0.4, 0.7], pikku: [0, 0, 2.4, 0, 0.55] }); this.setCamera([0, 2.6, 11.6], [0, -0.95, 0]); }

  // ----- reactions -----
  cheer() { this.chars.forEach((c, i) => setTimeout(() => { c.jump(1); if (c !== this.pikku) c.wave(); }, i * 120)); }
  bounce(it) { if (it) { it.pop = 1; } }
  wiggle(it) { if (it) it.wiggle = 1; }
  shake(it) { if (it) it.shake = 1; }
  starBurst(pos = [0, 3, 0.8]) {
    for (let k = 0; k < 7; k++) {
      const s = makeStar(['#ffcf3f', '#ff9f2e', '#ff4f9a', '#2ec4b6'][k % 4]);
      const it = this.addItem(s, { pos, scale: 0.22, bob: 0, kind: 'burst' });
      const a = (k / 7) * Math.PI * 2; it.vel = [Math.cos(a) * 2.6, 2.5 + Math.sin(a) * 1.8, 1.2]; it.life = 1.2;
    }
  }

  update(dt) {
    this.t += dt; const t = this.t;
    const k = 1 - Math.pow(0.02, dt);
    for (const key of ['pos', 'target']) for (let i = 0; i < 3; i++) this.cam[key][i] = lerp(this.cam[key][i], this.camGoal[key][i], k);
    this.r.camera.pos = this.cam.pos; this.r.camera.target = this.cam.target;
    // keep everything in frame on narrow (portrait) screens
    const aspect = this.r.aspect || 0.5; this.r.camera.fov = Math.max(58, (2 * Math.atan(0.29 / aspect) * 180) / Math.PI);
    this.clouds.forEach((c, i) => { c.pos[0] += dt * 0.12 * (i % 2 ? 1 : -1); if (c.pos[0] > 7) c.pos[0] = -7; if (c.pos[0] < -7) c.pos[0] = 7; });
    for (const c of this.chars) {
      if (c.goal) { const g = c.goal; c.root.pos[0] = lerp(c.root.pos[0], g[0], k); c.root.pos[2] = lerp(c.root.pos[2], g[2], k); c.root.rot[1] = lerp(c.root.rot[1], g[3], k); const s = lerp(c.root.scl[0], g[4], k); c.root.scl = [s, s, s]; }
      c.update(dt, this.beat);
    }
    for (const it of [...this.items]) {
      const n = it.node, age = t - it.born;
      if (it.kind === 'burst') {
        it.life -= dt; it.vel[1] -= 6 * dt;
        n.pos = n.pos.map((p, i) => p + it.vel[i] * dt); n.rot[2] += dt * 6;
        const s = Math.max(0.001, it.scale * Math.min(1, it.life * 2)); n.scl = [s, s, s];
        if (it.life <= 0) this.removeItem(it); continue;
      }
      const grow = it.hidden ? Math.max(0.001, 1 - age * 4) : ease(Math.min(1, age * 2.2));
      let s = it.scale * grow;
      if (it.pop > 0) { it.pop -= dt * 2; s *= 1 + Math.sin((1 - it.pop) * Math.PI) * 0.25; }
      if (this.beat != null && it.kind === 'letter') s *= 1 + Math.abs(Math.sin(this.beat * Math.PI)) * 0.06;
      n.scl = [s, s, s];
      n.pos[1] = it.base[1] + Math.sin(t * 1.8 + it.base[0]) * it.bob;
      n.pos[0] = it.base[0];
      n.rot[1] = Math.sin(t * 0.9 + it.base[0]) * 0.35 + (it.spinSpeed ? t * it.spinSpeed : 0);
      if (it.wiggle > 0) { it.wiggle -= dt * 1.5; n.rot[2] = Math.sin(it.wiggle * 25) * 0.3 * it.wiggle; n.rot[1] += (1 - it.wiggle) * Math.PI * 2; } else n.rot[2] = 0;
      if (it.shake > 0) { it.shake -= dt * 2.5; n.pos[0] = it.base[0] + Math.sin(it.shake * 40) * 0.12 * it.shake; }
      // object-specific idle animation
      n.walk(c => {
        if (c.name === 'spin') c.rot[2] = t * 0.6;
        if (c.name === 'flame') { c.scl = [1 + Math.sin(t * 13) * 0.08, 1 + Math.sin(t * 9) * 0.12, 1]; }
        if (c.name === 'yo') c.pos[1] = -0.25 - Math.abs(Math.sin(t * 2)) * 0.2;
      });
    }
  }
}
