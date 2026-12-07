// Original characters: Sitara (girl), Akash (boy), Pikku (baby elephant mascot).
import { mesh, group, sphere, capsule, lathe, torus, cylinder, tube, extrude, starPoly } from './engine.js';

const S = () => sphere(22);

function face(head, o) {
  // big glossy eyes
  const eyes = [];
  for (const sx of [-1, 1]) {
    const eye = group({ pos: [sx * 0.19, 0.52, 0.47] });
    eye.add(mesh(S(), '#2b1d2e', { scl: [0.105, 0.135, 0.07] }));
    eye.add(mesh(S(), '#ffffff', { pos: [0.035, 0.05, 0.05], scl: 0.035 }));
    eye.add(mesh(S(), '#ffffff', { pos: [-0.03, -0.04, 0.05], scl: 0.016 }));
    head.add(eye); eyes.push(eye);
    head.add(mesh(S(), o.blush, { pos: [sx * 0.33, 0.37, 0.43], scl: [0.085, 0.055, 0.04] }));
    // eyebrow
    head.add(mesh(capsule(0.02, 0.09), o.brow, { pos: [sx * 0.19, 0.73, 0.5], rot: [0, 0, Math.PI / 2 + sx * 0.25] }));
  }
  head.add(mesh(S(), o.nose, { pos: [0, 0.42, 0.55], scl: [0.045, 0.035, 0.035] }));
  const mouth = mesh(torus(0.1, 0.024, Math.PI, 16, 8), '#c2185b', { pos: [0, 0.33, 0.52], rot: [0, 0, Math.PI] });
  head.add(mouth);
  return { eyes, mouth };
}

function makeChild(o) {
  const root = group({ name: o.id });
  const body = group(); root.add(body);
  // legs + shoes
  const legs = [];
  for (const sx of [-1, 1]) {
    const leg = group({ pos: [sx * 0.15, 0.55, 0] });
    leg.add(mesh(capsule(0.11, 0.34), o.skin, { pos: [0, -0.24, 0] }));
    leg.add(mesh(S(), o.shoe, { pos: [0, -0.48, 0.06], scl: [0.15, 0.09, 0.21] }));
    body.add(leg); legs.push(leg);
  }
  if (o.style === 'girl') {
    // pattu langa (long skirt) with gold border
    body.add(mesh(lathe([[0, 0.2], [0.52, 0.2], [0.5, 0.35], [0.36, 0.8], [0.27, 1.0], [0, 1.02]], 28), o.bottom));
    body.add(mesh(torus(0.5, 0.045, Math.PI * 2, 32, 8), '#ffcf3f', { pos: [0, 0.24, 0], rot: [Math.PI / 2, 0, 0] }));
    body.add(mesh(torus(0.43, 0.025, Math.PI * 2, 32, 8), '#ffcf3f', { pos: [0, 0.42, 0], rot: [Math.PI / 2, 0, 0] }));
    body.add(mesh(lathe([[0, 0.9], [0.3, 0.92], [0.31, 1.1], [0.22, 1.3], [0, 1.32]], 24), o.top));
  } else {
    body.add(mesh(cylinder(0.33, 0.36, 0.26, 24), o.bottom, { pos: [0, 0.66, 0] }));
    body.add(mesh(lathe([[0, 0.72], [0.35, 0.74], [0.36, 0.95], [0.32, 1.18], [0.2, 1.3], [0, 1.32]], 24), o.top));
    // star badge
    body.add(mesh(extrude(starPoly(5, 1, 0.45), 0.4, 'badge'), '#ffcf3f', { pos: [0.13, 1.08, 0.33], scl: 0.08, rot: [-0.2, 0.3, 0] }));
  }
  // arms (pivot at shoulder)
  const arms = [];
  for (const sx of [-1, 1]) {
    const arm = group({ pos: [sx * 0.33, 1.2, 0], rot: [0, 0, sx * 0.25] });
    arm.add(mesh(capsule(0.09, 0.32), o.top, { pos: [0, -0.18, 0] }));
    arm.add(mesh(S(), o.skin, { pos: [0, -0.45, 0], scl: 0.1 }));
    body.add(arm); arms.push(arm);
  }
  // head
  const head = group({ pos: [0, 1.32, 0] });
  head.add(mesh(capsule(0.08, 0.06), o.skin, { pos: [0, 0.04, 0] }));
  head.add(mesh(S(), o.skin, { pos: [0, 0.5, 0], scl: [0.56, 0.53, 0.53] }));
  for (const sx of [-1, 1]) head.add(mesh(S(), o.skin, { pos: [sx * 0.55, 0.48, 0], scl: [0.08, 0.11, 0.07] }));
  // hair cap
  head.add(mesh(S(), o.hair, { pos: [0, 0.6, -0.07], scl: [0.59, 0.56, 0.56] }));
  const f = face(head, o);
  if (o.style === 'girl') {
    // fringe
    for (let i = -2; i <= 2; i++) head.add(mesh(S(), o.hair, { pos: [i * 0.13, 0.9 - Math.abs(i) * 0.04, 0.38 - Math.abs(i) * 0.05], scl: [0.15, 0.12, 0.1] }));
    // braid with jasmine down the back
    const braid = [];
    for (let i = 0; i < 5; i++) braid.push([0, 0.45 - i * 0.2, -0.55 - Math.sin(i * 0.5) * 0.05]);
    for (let i = 0; i < 5; i++) head.add(mesh(S(), o.hair, { pos: braid[i], scl: 0.13 - i * 0.012 }));
    for (let i = 0; i < 6; i++) head.add(mesh(S(), '#ffffff', { pos: [Math.sin(i * 1.1) * 0.14, 0.55 - i * 0.12, -0.6], scl: 0.05 }));
    head.add(mesh(torus(0.07, 0.03, Math.PI * 2, 16, 8), '#ff4f9a', { pos: [0, -0.43, -0.53], rot: [Math.PI / 2, 0, 0] }));
    // little bindi
    head.add(mesh(S(), '#e0245e', { pos: [0, 0.74, 0.52], scl: 0.028 }));
  } else {
    // spiky tufts
    const tufts = [[0, 1.05, 0.1, 0, -0.2], [0.2, 1.0, 0.05, -0.5, -0.1], [-0.2, 1.0, 0.05, 0.5, -0.1], [0.1, 1.0, 0.3, -0.2, -0.7], [-0.12, 0.98, 0.32, 0.3, -0.7], [0, 0.95, -0.3, 0, 0.5]];
    for (const [x, y, z, rz, rx] of tufts) head.add(mesh(lathe([[0.13, 0], [0, 0.26]], 12), o.hair, { pos: [x, y - 0.05, z], rot: [rx, 0, rz] }));
    for (let i = -2; i <= 2; i++) head.add(mesh(S(), o.hair, { pos: [i * 0.13, 0.88 - Math.abs(i) * 0.05, 0.4 - Math.abs(i) * 0.06], scl: [0.13, 0.08, 0.1] }));
  }
  body.add(head);
  return makeRig(root, { body, head, arms, legs, ...f });
}

export function makePikku() {
  const root = group({ name: 'pikku' });
  const body = group(); root.add(body);
  const C = '#8fc7ff', D = '#6fa9ea', P = '#ffb3c7';
  body.add(mesh(S(), C, { pos: [0, 0.62, -0.05], scl: [0.55, 0.5, 0.6] }));
  body.add(mesh(S(), '#d8ecff', { pos: [0, 0.55, 0.3], scl: [0.38, 0.33, 0.28] }));
  const legs = [];
  for (const [x, z] of [[-0.3, 0.25], [0.3, 0.25], [-0.3, -0.3], [0.3, -0.3]]) {
    const leg = group({ pos: [x, 0.35, z] });
    leg.add(mesh(cylinder(0.15, 0.17, 0.4, 16), C, { pos: [0, -0.15, 0] }));
    leg.add(mesh(cylinder(0.175, 0.175, 0.06, 16), '#eef6ff', { pos: [0, -0.33, 0] }));
    body.add(leg); legs.push(leg);
  }
  body.add(mesh(capsule(0.04, 0.12), D, { pos: [0, 0.6, -0.68], rot: [-0.8, 0, 0] }));
  // collar + golden bell
  body.add(mesh(torus(0.3, 0.05, Math.PI * 2, 24, 8), '#ff5d73', { pos: [0, 0.92, 0.25], rot: [Math.PI / 2 - 0.35, 0, 0] }));
  const bell = mesh(S(), '#ffcf3f', { pos: [0, 0.75, 0.52], scl: 0.09 });
  body.add(bell);
  const head = group({ pos: [0, 1.15, 0.3] });
  head.add(mesh(S(), C, { scl: [0.47, 0.44, 0.44] }));
  const ears = [];
  for (const sx of [-1, 1]) {
    const ear = group({ pos: [sx * 0.42, 0.05, -0.05], rot: [0, sx * 0.5, 0] });
    ear.add(mesh(S(), C, { pos: [sx * 0.22, 0, 0], scl: [0.32, 0.36, 0.07] }));
    ear.add(mesh(S(), P, { pos: [sx * 0.22, 0, 0.04], scl: [0.22, 0.26, 0.05] }));
    head.add(ear); ears.push(ear);
  }
  const eyes = [];
  for (const sx of [-1, 1]) {
    const eye = group({ pos: [sx * 0.17, 0.08, 0.38] });
    eye.add(mesh(S(), '#22223b', { scl: [0.075, 0.095, 0.05] }));
    eye.add(mesh(S(), '#ffffff', { pos: [0.025, 0.035, 0.035], scl: 0.025 }));
    head.add(eye); eyes.push(eye);
    head.add(mesh(S(), P, { pos: [sx * 0.27, -0.08, 0.33], scl: [0.07, 0.045, 0.03] }));
  }
  // curly trunk
  const trunk = group({ pos: [0, -0.08, 0.38] });
  const pts = []; for (let i = 0; i <= 12; i++) { const t = i / 12; pts.push([0, -t * 0.42 + Math.max(0, t - 0.7) * 0.9, 0.08 + t * 0.3 - Math.max(0, t - 0.75) * 0.5]); }
  trunk.add(mesh(tube(pts, 0.085, 12, 'pikku-trunk'), C));
  head.add(trunk);
  const mouth = mesh(torus(0.06, 0.018, Math.PI, 12, 6), '#c2185b', { pos: [0.14, -0.19, 0.36], rot: [0, 0.4, Math.PI] });
  head.add(mouth);
  body.add(head);
  return makeRig(root, { body, head, arms: [], legs, eyes, mouth, ears, trunk, elephant: true });
}

// Animation rig shared by all characters.
function makeRig(root, parts) {
  const rig = {
    root, ...parts, t: Math.random() * 10, blinkAt: 1 + Math.random() * 3, jumpV: 0, jumpY: 0,
    waveT: 0, danceAmt: 0, spinT: 0,
    jump(power = 1) { if (this.jumpY <= 0.001) this.jumpV = 3.2 * power; },
    wave() { this.waveT = 1.6; },
    spin() { this.spinT = 1; },
    update(dt, beat = null) {
      this.t += dt;
      const t = this.t;
      // jump physics
      if (this.jumpV !== 0 || this.jumpY > 0) {
        this.jumpY += this.jumpV * dt; this.jumpV -= 12 * dt;
        if (this.jumpY <= 0) { this.jumpY = 0; this.jumpV = 0; }
      }
      const dance = beat != null ? Math.abs(Math.sin(beat * Math.PI)) * 0.12 : 0;
      this.body.pos[1] = this.jumpY + Math.sin(t * 2.2) * 0.025 + dance;
      this.body.rot[2] = beat != null ? Math.sin(beat * Math.PI) * 0.08 : Math.sin(t * 1.1) * 0.02;
      if (this.spinT > 0) { this.spinT -= dt * 1.4; this.body.rot[1] = (1 - Math.max(0, this.spinT)) * Math.PI * 2; } else this.body.rot[1] = 0;
      this.head.rot[2] = Math.sin(t * 1.3) * 0.06; this.head.rot[0] = Math.sin(t * 0.9) * 0.04;
      // blink
      this.blinkAt -= dt;
      const closed = this.blinkAt < 0 && this.blinkAt > -0.12;
      if (this.blinkAt < -0.12) this.blinkAt = 2 + Math.random() * 3;
      this.eyes.forEach(e => e.scl[1] = closed ? 0.12 : 1);
      // arms
      if (this.arms.length) {
        const [l, r] = this.arms;
        if (this.waveT > 0) { this.waveT -= dt; r.rot[2] = 2.5 + Math.sin(t * 14) * 0.35; }
        else if (beat != null) { r.rot[2] = 0.6 + Math.abs(Math.sin(beat * Math.PI)) * 1.6; }
        else r.rot[2] = 0.25 + Math.sin(t * 1.7) * 0.05;
        l.rot[2] = beat != null ? -0.6 - Math.abs(Math.cos(beat * Math.PI)) * 1.6 : (this.jumpY > 0 ? -2.4 : -0.25 - Math.sin(t * 1.7) * 0.05);
        if (this.jumpY > 0 && this.waveT <= 0) r.rot[2] = 2.4;
      }
      if (this.elephant) {
        const flap = beat != null ? Math.sin(beat * Math.PI * 2) * 0.4 : Math.sin(t * 3) * 0.15;
        this.ears[0].rot[1] = -0.5 - flap; this.ears[1].rot[1] = 0.5 + flap;
        this.trunk.rot[0] = Math.sin(t * 2) * 0.15 - (this.jumpY > 0 ? 0.9 : 0);
        this.trunk.rot[2] = Math.sin(t * 1.3) * 0.12;
      }
    },
  };
  return rig;
}

export const makeSitara = () => makeChild({ id: 'sitara', style: 'girl', skin: '#c98a5e', hair: '#2a1a14', top: '#9b6bff', bottom: '#ff4f9a', shoe: '#ffcf3f', blush: '#ff8fa3', brow: '#2a1a14', nose: '#b97850' });
export const makeAkash = () => makeChild({ id: 'akash', style: 'boy', skin: '#b87a50', hair: '#3a2416', top: '#1fb5a5', bottom: '#2b4c9b', shoe: '#ff5a3c', blush: '#ff8f8f', brow: '#3a2416', nose: '#a66a44' });
