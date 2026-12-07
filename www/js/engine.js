// Akshara Thota — tiny dependency-free WebGL toon renderer.
// Everything 3D in the app is built from code with these primitives.

// ---------- math (column-major 4x4) ----------
export const M4 = {
  ident() { const m = new Float32Array(16); m[0] = m[5] = m[10] = m[15] = 1; return m; },
  mul(a, b, out = new Float32Array(16)) {
    const r = new Float32Array(16);
    for (let i = 0; i < 4; i++) for (let j = 0; j < 4; j++) {
      let s = 0; for (let k = 0; k < 4; k++) s += a[k * 4 + j] * b[i * 4 + k];
      r[i * 4 + j] = s;
    }
    out.set(r); return out;
  },
  compose(p, r, s, out = new Float32Array(16)) {
    const a = Math.cos(r[0]), b = Math.sin(r[0]), c = Math.cos(r[1]), d = Math.sin(r[1]), e = Math.cos(r[2]), f = Math.sin(r[2]);
    const ae = a * e, af = a * f, be = b * e, bf = b * f;
    out[0] = c * e * s[0]; out[1] = (af + be * d) * s[0]; out[2] = (bf - ae * d) * s[0]; out[3] = 0;
    out[4] = -c * f * s[1]; out[5] = (ae - bf * d) * s[1]; out[6] = (be + af * d) * s[1]; out[7] = 0;
    out[8] = d * s[2]; out[9] = -b * c * s[2]; out[10] = a * c * s[2]; out[11] = 0;
    out[12] = p[0]; out[13] = p[1]; out[14] = p[2]; out[15] = 1;
    return out;
  },
  perspective(fovy, aspect, near, far) {
    const f = 1 / Math.tan(fovy / 2), m = new Float32Array(16);
    m[0] = f / aspect; m[5] = f; m[10] = (far + near) / (near - far); m[11] = -1; m[14] = 2 * far * near / (near - far);
    return m;
  },
  lookAt(eye, t, up = [0, 1, 0]) {
    const z = V.norm(V.sub(eye, t)), x = V.norm(V.cross(up, z)), y = V.cross(z, x), m = new Float32Array(16);
    m[0] = x[0]; m[1] = y[0]; m[2] = z[0];
    m[4] = x[1]; m[5] = y[1]; m[6] = z[1];
    m[8] = x[2]; m[9] = y[2]; m[10] = z[2];
    m[12] = -V.dot(x, eye); m[13] = -V.dot(y, eye); m[14] = -V.dot(z, eye); m[15] = 1;
    return { m, x, y, z };
  },
  normalMat(m) {
    const a = m[0], b = m[1], c = m[2], d = m[4], e = m[5], f = m[6], g = m[8], h = m[9], i = m[10];
    const A = e * i - f * h, B = -(d * i - f * g), C = d * h - e * g;
    const det = a * A + b * B + c * C || 1e-6, k = 1 / det;
    // inverse-transpose of the 3x3 (column-major output)
    return new Float32Array([
      A * k, B * k, C * k,
      -(b * i - c * h) * k, (a * i - c * g) * k, -(a * h - b * g) * k,
      (b * f - c * e) * k, -(a * f - c * d) * k, (a * e - b * d) * k,
    ]);
  },
  transformPoint(m, p) {
    return [m[0] * p[0] + m[4] * p[1] + m[8] * p[2] + m[12], m[1] * p[0] + m[5] * p[1] + m[9] * p[2] + m[13], m[2] * p[0] + m[6] * p[1] + m[10] * p[2] + m[14]];
  },
};
export const V = {
  sub: (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]],
  add: (a, b) => [a[0] + b[0], a[1] + b[1], a[2] + b[2]],
  scale: (a, s) => [a[0] * s, a[1] * s, a[2] * s],
  dot: (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2],
  cross: (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]],
  len: (a) => Math.hypot(a[0], a[1], a[2]),
  norm(a) { const l = Math.hypot(a[0], a[1], a[2]) || 1; return [a[0] / l, a[1] / l, a[2] / l]; },
};

export function hex(c) {
  const n = parseInt(c.replace('#', ''), 16);
  return [((n >> 16) & 255) / 255, ((n >> 8) & 255) / 255, (n & 255) / 255];
}

// ---------- geometry ----------
const geoCache = new Map();
function cached(key, fn) { if (!geoCache.has(key)) geoCache.set(key, fn()); return geoCache.get(key); }

function makeGeo(pos, nrm, idx) { return { pos: new Float32Array(pos), nrm: new Float32Array(nrm), idx: new Uint32Array(idx) }; }

// Revolve a [r, y] profile (bottom to top) around the Y axis.
export function lathe(profile, seg = 24) {
  const key = 'lathe' + seg + JSON.stringify(profile);
  return cached(key, () => {
    const pos = [], nrm = [], idx = [], n = profile.length;
    const same = (p, q) => p && q && Math.abs(p[0] - q[0]) < 1e-6 && Math.abs(p[1] - q[1]) < 1e-6;
    for (let i = 0; i < n; i++) {
      const p = profile[i];
      let t;
      if (same(p, profile[i + 1])) t = [p[0] - profile[Math.max(0, i - 1)][0], p[1] - profile[Math.max(0, i - 1)][1]];
      else if (same(p, profile[i - 1])) t = [profile[Math.min(n - 1, i + 1)][0] - p[0], profile[Math.min(n - 1, i + 1)][1] - p[1]];
      else { const a = profile[Math.max(0, i - 1)], b = profile[Math.min(n - 1, i + 1)]; t = [b[0] - a[0], b[1] - a[1]]; }
      let nr = t[1], ny = -t[0]; const l = Math.hypot(nr, ny) || 1; nr /= l; ny /= l;
      for (let s = 0; s <= seg; s++) {
        const a = (s / seg) * Math.PI * 2, c = Math.cos(a), si = Math.sin(a);
        pos.push(p[0] * c, p[1], p[0] * si); nrm.push(nr * c, ny, nr * si);
      }
    }
    for (let i = 0; i < n - 1; i++) {
      if (same(profile[i], profile[i + 1])) continue;
      for (let s = 0; s < seg; s++) {
        const a = i * (seg + 1) + s, b = a + seg + 1;
        idx.push(a, b, a + 1, b, b + 1, a + 1);
      }
    }
    return makeGeo(pos, nrm, idx);
  });
}

export function sphere(seg = 20) {
  const prof = []; const rings = Math.max(6, Math.floor(seg / 2));
  for (let i = 0; i <= rings; i++) { const t = (i / rings) * Math.PI; prof.push([Math.sin(t), -Math.cos(t)]); }
  return lathe(prof, seg);
}
export function cylinder(rt = 1, rb = 1, h = 1, seg = 20) {
  return lathe([[0, -h / 2], [rb, -h / 2], [rb, -h / 2], [rt, h / 2], [rt, h / 2], [0, h / 2]], seg);
}
export function capsule(r = 0.5, len = 1, seg = 16) {
  const prof = [], k = 6;
  for (let i = 0; i <= k; i++) { const t = (i / k) * Math.PI / 2; prof.push([Math.sin(t) * r, -len / 2 - Math.cos(t) * r]); }
  for (let i = 0; i <= k; i++) { const t = Math.PI / 2 + (i / k) * Math.PI / 2; prof.push([Math.sin(t) * r, len / 2 - Math.cos(t) * r]); }
  return lathe(prof, seg);
}
export function torus(R = 1, r = 0.25, arc = Math.PI * 2, seg = 32, tseg = 12) {
  return cached(`torus${R},${r},${arc},${seg},${tseg}`, () => {
    const pos = [], nrm = [], idx = [];
    for (let i = 0; i <= seg; i++) {
      const u = (i / seg) * arc, cu = Math.cos(u), su = Math.sin(u);
      for (let j = 0; j <= tseg; j++) {
        const v = (j / tseg) * Math.PI * 2, cv = Math.cos(v), sv = Math.sin(v);
        pos.push((R + r * cv) * cu, (R + r * cv) * su, r * sv); nrm.push(cv * cu, cv * su, sv);
      }
    }
    for (let i = 0; i < seg; i++) for (let j = 0; j < tseg; j++) {
      const a = i * (tseg + 1) + j, b = a + tseg + 1; idx.push(a, b, a + 1, b, b + 1, a + 1);
    }
    return makeGeo(pos, nrm, idx);
  });
}
export function box(w = 1, h = 1, d = 1) {
  return cached(`box${w},${h},${d}`, () => {
    const x = w / 2, y = h / 2, z = d / 2, pos = [], nrm = [], idx = [];
    const faces = [
      [[1, 0, 0], [[x, -y, -z], [x, y, -z], [x, y, z], [x, -y, z]]], [[-1, 0, 0], [[-x, -y, z], [-x, y, z], [-x, y, -z], [-x, -y, -z]]],
      [[0, 1, 0], [[-x, y, -z], [-x, y, z], [x, y, z], [x, y, -z]]], [[0, -1, 0], [[-x, -y, z], [-x, -y, -z], [x, -y, -z], [x, -y, z]]],
      [[0, 0, 1], [[-x, -y, z], [x, -y, z], [x, y, z], [-x, y, z]]], [[0, 0, -1], [[x, -y, -z], [-x, -y, -z], [-x, y, -z], [x, y, -z]]],
    ];
    faces.forEach(([n, vs], f) => { vs.forEach(v => { pos.push(...v); nrm.push(...n); }); const o = f * 4; idx.push(o, o + 1, o + 2, o, o + 2, o + 3); });
    return makeGeo(pos, nrm, idx);
  });
}
// Extrude a star-shaped 2D polygon (fan from centroid) along Z.
export function extrude(poly, depth = 0.2, key = null) {
  const build = () => {
    const pos = [], nrm = [], idx = [], n = poly.length, z = depth / 2;
    let cx = 0, cy = 0; poly.forEach(p => { cx += p[0]; cy += p[1]; }); cx /= n; cy /= n;
    for (const [sz, nz] of [[z, 1], [-z, -1]]) {
      const o = pos.length / 3; pos.push(cx, cy, sz); nrm.push(0, 0, nz);
      poly.forEach(p => { pos.push(p[0], p[1], sz); nrm.push(0, 0, nz); });
      for (let i = 0; i < n; i++) idx.push(o, o + 1 + i, o + 1 + ((i + 1) % n));
    }
    for (let i = 0; i < n; i++) {
      const a = poly[i], b = poly[(i + 1) % n], dx = b[0] - a[0], dy = b[1] - a[1], l = Math.hypot(dx, dy) || 1;
      const nx = dy / l, ny = -dx / l, o = pos.length / 3;
      pos.push(a[0], a[1], z, b[0], b[1], z, b[0], b[1], -z, a[0], a[1], -z);
      for (let k = 0; k < 4; k++) nrm.push(nx, ny, 0);
      idx.push(o, o + 1, o + 2, o, o + 2, o + 3);
    }
    return makeGeo(pos, nrm, idx);
  };
  return key ? cached('ext' + key, build) : build();
}
export function starPoly(points = 5, outer = 1, inner = 0.45) {
  const p = [];
  for (let i = 0; i < points * 2; i++) { const a = Math.PI / 2 + (i / (points * 2)) * Math.PI * 2, r = i % 2 ? inner : outer; p.push([Math.cos(a) * r, Math.sin(a) * r]); }
  return p;
}

// Merge geometries, each with an optional transform matrix.
export function merge(parts) {
  const pos = [], nrm = [], idx = [];
  for (const { geo, m } of parts) {
    const o = pos.length / 3, nm = m ? M4.normalMat(m) : null;
    for (let i = 0; i < geo.pos.length; i += 3) {
      const p = [geo.pos[i], geo.pos[i + 1], geo.pos[i + 2]], n = [geo.nrm[i], geo.nrm[i + 1], geo.nrm[i + 2]];
      if (m) {
        pos.push(...M4.transformPoint(m, p));
        nrm.push(...V.norm([nm[0] * n[0] + nm[3] * n[1] + nm[6] * n[2], nm[1] * n[0] + nm[4] * n[1] + nm[7] * n[2], nm[2] * n[0] + nm[5] * n[1] + nm[8] * n[2]]));
      } else { pos.push(...p); nrm.push(...n); }
    }
    for (let i = 0; i < geo.idx.length; i++) idx.push(geo.idx[i] + o);
  }
  return makeGeo(pos, nrm, idx);
}

// Round tube through 3D points, with ball joints at corners and ends.
export function tube(points, r = 0.1, seg = 12, key = null) {
  const build = () => {
    points = points.filter((p, i) => i === 0 || V.len(V.sub(p, points[i - 1])) > 1e-4);
    const pos = [], nrm = [], idx = [], n = points.length;
    let prevN = null;
    for (let i = 0; i < n; i++) {
      const a = points[Math.max(0, i - 1)], b = points[Math.min(n - 1, i + 1)];
      const t = V.norm(V.sub(b, a));
      let nn = prevN ? V.norm(V.sub(prevN, V.scale(t, V.dot(prevN, t)))) : V.norm(V.cross(t, Math.abs(t[2]) < 0.9 ? [0, 0, 1] : [1, 0, 0]));
      if (!isFinite(nn[0]) || V.len(nn) < 0.5) nn = V.norm(V.cross(t, [0, 0, 1]));
      prevN = nn; const bn = V.cross(t, nn);
      for (let s = 0; s <= seg; s++) {
        const ang = (s / seg) * Math.PI * 2, c = Math.cos(ang), si = Math.sin(ang);
        const d = [nn[0] * c + bn[0] * si, nn[1] * c + bn[1] * si, nn[2] * c + bn[2] * si];
        pos.push(points[i][0] + d[0] * r, points[i][1] + d[1] * r, points[i][2] + d[2] * r); nrm.push(...d);
      }
    }
    for (let i = 0; i < n - 1; i++) for (let s = 0; s < seg; s++) {
      const a = i * (seg + 1) + s, b = a + seg + 1; idx.push(a, b, a + 1, b, b + 1, a + 1);
    }
    const parts = [{ geo: makeGeo(pos, nrm, idx) }], sp = sphere(14);
    for (let i = 0; i < n; i++) {
      let joint = i === 0 || i === n - 1;
      if (!joint) {
        const d1 = V.norm(V.sub(points[i], points[i - 1])), d2 = V.norm(V.sub(points[i + 1], points[i]));
        joint = V.dot(d1, d2) < 0.94;
      }
      if (joint) parts.push({ geo: sp, m: M4.compose(points[i], [0, 0, 0], [r, r, r]) });
    }
    return merge(parts);
  };
  return key ? cached('tube' + key, build) : build();
}

// ---------- scene graph ----------
export class Node {
  constructor(geo = null, color = '#ffffff', o = {}) {
    this.geo = geo; this.color = typeof color === 'string' ? hex(color) : color;
    this.color2 = o.color2 ? hex(o.color2) : [0, 0, 0];
    this.pos = o.pos ? [...o.pos] : [0, 0, 0]; this.rot = o.rot ? [...o.rot] : [0, 0, 0]; this.scl = o.scl ? (typeof o.scl === 'number' ? [o.scl, o.scl, o.scl] : [...o.scl]) : [1, 1, 1];
    this.alpha = o.alpha ?? 1; this.emissive = o.emissive ?? 0; this.pattern = o.pattern ?? 0; this.patFreq = o.patFreq ?? 9; this.spec = o.spec ?? 1;
    this.visible = true; this.children = []; this.parent = null; this.world = M4.ident(); this.local = M4.ident();
    this.pick = null; this.name = o.name || '';
  }
  add(...nodes) { for (const n of nodes) { if (n) { n.parent = this; this.children.push(n); } } return this; }
  remove(n) { const i = this.children.indexOf(n); if (i >= 0) this.children.splice(i, 1); n.parent = null; }
  clear() { this.children.forEach(c => c.parent = null); this.children = []; }
  walk(fn) { fn(this); this.children.forEach(c => c.walk(fn)); }
}
export const mesh = (geo, color, o) => new Node(geo, color, o);
export const group = (o = {}) => new Node(null, '#fff', o);

// ---------- renderer ----------
const VS = `
attribute vec3 aPos; attribute vec3 aNrm;
uniform mat4 uModel; uniform mat4 uVP; uniform mat3 uNM;
varying vec3 vN; varying vec3 vW; varying vec3 vL;
void main(){ vec4 w = uModel * vec4(aPos,1.0); vW = w.xyz; vL = aPos; vN = normalize(uNM * aNrm); gl_Position = uVP * w; }`;
const FS = `
precision mediump float;
varying vec3 vN; varying vec3 vW; varying vec3 vL;
uniform vec3 uColor; uniform vec3 uColor2; uniform float uAlpha; uniform float uEmis; uniform float uPat; uniform float uFreq; uniform float uSpec;
uniform vec3 uEye; uniform vec3 uLight;
void main(){
  vec3 n = normalize(vN);
  vec3 base = uColor;
  if (uPat > 0.5 && uPat < 1.5) { if (sin(vL.x * uFreq) > 0.25) base = uColor2; }
  else if (uPat > 1.5 && uPat < 2.5) { if (sin(atan(vL.z, vL.x) * uFreq) > 0.2) base = uColor2; }
  else if (uPat > 2.5) { if (sin(vL.y * uFreq) > 0.3) base = uColor2; }
  vec3 l = normalize(uLight);
  float d = dot(n, l);
  float band = d > 0.5 ? 1.0 : (d > 0.0 ? 0.82 : 0.66);
  vec3 v = normalize(uEye - vW);
  float rim = pow(1.0 - max(dot(n, v), 0.0), 3.0);
  float hemi = 0.5 + 0.5 * n.y;
  vec3 col = base * (band * 0.86 + 0.14 * hemi);
  col += rim * 0.22 * vec3(1.0, 0.97, 0.9);
  float s = pow(max(dot(n, normalize(l + v)), 0.0), 50.0);
  col += step(0.55, s) * 0.22 * uSpec;
  col = mix(col, base * 1.12 + 0.05, uEmis);
  gl_FragColor = vec4(col, uAlpha);
}`;

export class Renderer {
  constructor(canvas) {
    this.canvas = canvas;
    const opts = { antialias: true, alpha: true, premultipliedAlpha: false, powerPreference: 'low-power' };
    const gl = canvas.getContext('webgl2', opts) || canvas.getContext('webgl', opts);
    if (!gl) throw new Error('WebGL not available');
    this.gl = gl; this.isGL2 = typeof WebGL2RenderingContext !== 'undefined' && gl instanceof WebGL2RenderingContext;
    if (!this.isGL2) gl.getExtension('OES_element_index_uint');
    const sh = (t, s) => { const o = gl.createShader(t); gl.shaderSource(o, s); gl.compileShader(o); if (!gl.getShaderParameter(o, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(o)); return o; };
    const p = gl.createProgram(); gl.attachShader(p, sh(gl.VERTEX_SHADER, VS)); gl.attachShader(p, sh(gl.FRAGMENT_SHADER, FS)); gl.linkProgram(p);
    this.prog = p; gl.useProgram(p);
    this.loc = {}; ['uModel', 'uVP', 'uNM', 'uColor', 'uColor2', 'uAlpha', 'uEmis', 'uPat', 'uFreq', 'uSpec', 'uEye', 'uLight'].forEach(n => this.loc[n] = gl.getUniformLocation(p, n));
    this.aPos = gl.getAttribLocation(p, 'aPos'); this.aNrm = gl.getAttribLocation(p, 'aNrm');
    gl.enable(gl.DEPTH_TEST); gl.disable(gl.CULL_FACE); gl.clearColor(0, 0, 0, 0);
    gl.blendFunc(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA);
    this.bufs = new WeakMap(); this.light = V.norm([0.5, 1.0, 0.8]);
    this.camera = { pos: [0, 2, 9], target: [0, 1.5, 0], fov: 45 };
  }
  resize() {
    const dpr = Math.min(window.devicePixelRatio || 1, 2), c = this.canvas;
    const w = Math.round(c.clientWidth * dpr), h = Math.round(c.clientHeight * dpr);
    if (c.width !== w || c.height !== h) { c.width = w; c.height = h; }
    this.gl.viewport(0, 0, w, h); this.aspect = w / Math.max(1, h);
  }
  buf(geo) {
    let b = this.bufs.get(geo); if (b) return b; const gl = this.gl;
    b = { pos: gl.createBuffer(), nrm: gl.createBuffer(), idx: gl.createBuffer(), count: geo.idx.length };
    gl.bindBuffer(gl.ARRAY_BUFFER, b.pos); gl.bufferData(gl.ARRAY_BUFFER, geo.pos, gl.STATIC_DRAW);
    gl.bindBuffer(gl.ARRAY_BUFFER, b.nrm); gl.bufferData(gl.ARRAY_BUFFER, geo.nrm, gl.STATIC_DRAW);
    gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, b.idx); gl.bufferData(gl.ELEMENT_ARRAY_BUFFER, geo.idx, gl.STATIC_DRAW);
    this.bufs.set(geo, b); return b;
  }
  view() {
    const cam = this.camera, la = M4.lookAt(cam.pos, cam.target);
    const proj = M4.perspective((cam.fov * Math.PI) / 180, this.aspect || 1, 0.1, 100);
    return { vp: M4.mul(proj, la.m), basis: la };
  }
  render(root) {
    const gl = this.gl; this.resize();
    gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
    const { vp } = this.view(); this.lastVP = vp;
    const opaque = [], trans = [];
    const visit = (n, parentM, vis) => {
      if (!n.visible || !vis) return;
      M4.compose(n.pos, n.rot, n.scl, n.local);
      if (parentM) M4.mul(parentM, n.local, n.world); else n.world.set(n.local);
      if (n.geo) (n.alpha < 1 ? trans : opaque).push(n);
      for (const c of n.children) visit(c, n.world, true);
    };
    visit(root, null, true);
    gl.uniformMatrix4fv(this.loc.uVP, false, vp);
    gl.uniform3fv(this.loc.uEye, this.camera.pos); gl.uniform3fv(this.loc.uLight, this.light);
    const draw = (n) => {
      const b = this.buf(n.geo);
      gl.bindBuffer(gl.ARRAY_BUFFER, b.pos); gl.enableVertexAttribArray(this.aPos); gl.vertexAttribPointer(this.aPos, 3, gl.FLOAT, false, 0, 0);
      gl.bindBuffer(gl.ARRAY_BUFFER, b.nrm); gl.enableVertexAttribArray(this.aNrm); gl.vertexAttribPointer(this.aNrm, 3, gl.FLOAT, false, 0, 0);
      gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, b.idx);
      gl.uniformMatrix4fv(this.loc.uModel, false, n.world); gl.uniformMatrix3fv(this.loc.uNM, false, M4.normalMat(n.world));
      gl.uniform3fv(this.loc.uColor, n.color); gl.uniform3fv(this.loc.uColor2, n.color2);
      gl.uniform1f(this.loc.uAlpha, n.alpha); gl.uniform1f(this.loc.uEmis, n.emissive); gl.uniform1f(this.loc.uPat, n.pattern); gl.uniform1f(this.loc.uFreq, n.patFreq); gl.uniform1f(this.loc.uSpec, n.spec);
      gl.drawElements(gl.TRIANGLES, b.count, gl.UNSIGNED_INT, 0);
    };
    gl.disable(gl.BLEND); gl.depthMask(true); opaque.forEach(draw);
    gl.enable(gl.BLEND); gl.depthMask(false); trans.forEach(draw); gl.depthMask(true);
  }
  // Tap picking against nodes that have .pick = { radius, center?, onTap }
  pickAt(root, clientX, clientY) {
    const r = this.canvas.getBoundingClientRect();
    const nx = ((clientX - r.left) / r.width) * 2 - 1, ny = -(((clientY - r.top) / r.height) * 2 - 1);
    const { basis } = this.view(), th = Math.tan((this.camera.fov * Math.PI) / 360);
    const dir = V.norm(V.add(V.add(V.scale(basis.x, nx * th * this.aspect), V.scale(basis.y, ny * th)), V.scale(basis.z, -1)));
    const o = this.camera.pos; let best = null, bestT = Infinity;
    root.walk(n => {
      if (!n.pick || !n.visible) return;
      let p = n.parent, vis = true; while (p) { if (!p.visible) vis = false; p = p.parent; } if (!vis) return;
      const c = M4.transformPoint(n.world, n.pick.center || [0, 0, 0]);
      const s = Math.hypot(n.world[0], n.world[1], n.world[2]), rad = n.pick.radius * s;
      const oc = V.sub(c, o), t = V.dot(oc, dir), d2 = V.dot(oc, oc) - t * t;
      if (t > 0 && d2 < rad * rad && t < bestT) { bestT = t; best = n; }
    });
    return best;
  }
}
