// Confetti + flying star celebrations (2D overlay).
const COLORS = ['#ff4f9a', '#ffcf3f', '#2ec4b6', '#8e6cf0', '#ff7a45', '#3fb950', '#5a7dff'];

export function confetti(canvas, ms = 2200) {
  const ctx = canvas.getContext('2d'), dpr = Math.min(2, devicePixelRatio || 1);
  const W = canvas.width = innerWidth * dpr, H = canvas.height = innerHeight * dpr;
  const parts = Array.from({ length: 140 }, () => ({
    x: W / 2 + (Math.random() - 0.5) * W * 0.3, y: H * 0.45, vx: (Math.random() - 0.5) * 22 * dpr, vy: (-Math.random() * 22 - 8) * dpr,
    r: (5 + Math.random() * 7) * dpr, c: COLORS[(Math.random() * COLORS.length) | 0], a: Math.random() * 6, va: (Math.random() - 0.5) * 0.4, star: Math.random() < 0.3,
  }));
  const end = performance.now() + ms;
  (function frame() {
    ctx.clearRect(0, 0, W, H);
    const left = end - performance.now(); if (left <= 0) return;
    ctx.globalAlpha = Math.min(1, left / 500);
    for (const p of parts) {
      p.vy += 0.7 * dpr; p.vx *= 0.99; p.x += p.vx; p.y += p.vy; p.a += p.va;
      ctx.save(); ctx.translate(p.x, p.y); ctx.rotate(p.a); ctx.fillStyle = p.c;
      if (p.star) { ctx.beginPath(); for (let i = 0; i < 10; i++) { const r = i % 2 ? p.r * 0.45 : p.r, an = (i / 10) * Math.PI * 2; ctx.lineTo(Math.cos(an) * r, Math.sin(an) * r); } ctx.fill(); }
      else ctx.fillRect(-p.r / 2, -p.r / 3, p.r, p.r * 0.66);
      ctx.restore();
    }
    requestAnimationFrame(frame);
  })();
}

// Big star pops in the middle, then flies to the target element (the star counter).
export function flyStar(target) {
  const s = document.createElement('div'); s.className = 'fly-star'; s.innerHTML = starSVG();
  document.body.appendChild(s);
  const tr = target.getBoundingClientRect();
  requestAnimationFrame(() => s.classList.add('pop'));
  setTimeout(() => {
    s.style.transition = 'transform .7s cubic-bezier(.5,-0.3,.6,1), opacity .7s';
    const dx = tr.left + tr.width / 2 - innerWidth / 2, dy = tr.top + tr.height / 2 - innerHeight / 2;
    s.style.transform = `translate(calc(-50% + ${dx}px), calc(-50% + ${dy}px)) scale(.2)`;
    s.style.opacity = '0.4';
  }, 900);
  setTimeout(() => { s.remove(); target.classList.add('bump'); setTimeout(() => target.classList.remove('bump'), 400); }, 1650);
}
export const starSVG = (fill = '#ffcf3f') => `<svg viewBox="0 0 24 24"><path fill="${fill}" stroke="#e59a00" stroke-width="1.2" stroke-linejoin="round" d="M12 2.3l2.9 6 6.6.8-4.9 4.6 1.3 6.5L12 17l-5.9 3.2 1.3-6.5L2.5 9.1l6.6-.8z"/></svg>`;
