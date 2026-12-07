// Akshara Thota — app shell: screens, lesson flow, activities, rewards.
import { LETTERS, CHARACTERS, ACTIVITIES, PRAISE, TRY_AGAIN } from './data.js';
import { Stage } from './stage.js';
import { makeLetter, makeObject } from './objects.js';
import { Player, SFX, audioReady, setAudio } from './audio.js';
import { Speech } from './speech.js';
import { Store } from './store.js';
import { startTrace } from './trace.js';
import { confetti, flyStar, starSVG } from './fx.js';

const $ = s => document.querySelector(s), $$ = s => [...document.querySelectorAll(s)];
const ICON = {
  play: '<svg viewBox="0 0 24 24"><path d="M8 5.5v13l11-6.5z" fill="currentColor"/></svg>',
  pause: '<svg viewBox="0 0 24 24"><rect x="6.5" y="5" width="4" height="14" rx="1.5" fill="currentColor"/><rect x="13.5" y="5" width="4" height="14" rx="1.5" fill="currentColor"/></svg>',
  replay: '<svg viewBox="0 0 24 24"><path d="M12 5V2L7 6l5 4V7a5 5 0 1 1-5 5H5a7 7 0 1 0 7-7z" fill="currentColor"/></svg>',
  speaker: '<svg viewBox="0 0 24 24"><path d="M4 9h4l5-4v14l-5-4H4z" fill="currentColor"/><path d="M16 8.5a5 5 0 0 1 0 7M18.5 6a8.5 8.5 0 0 1 0 12" stroke="currentColor" stroke-width="2" fill="none" stroke-linecap="round"/></svg>',
  sing: '<svg viewBox="0 0 24 24"><circle cx="9" cy="8" r="4" fill="currentColor"/><path d="M3 20c0-4 3-6 6-6s6 2 6 6" fill="currentColor"/><path d="M17 4.5q2.5 2.5 0 5M19.5 2.5q4.5 4.5 0 9" stroke="currentColor" stroke-width="1.8" fill="none" stroke-linecap="round"/></svg>',
  back: '<svg viewBox="0 0 24 24"><path d="M15 4l-8 8 8 8" stroke="currentColor" stroke-width="3.2" fill="none" stroke-linecap="round" stroke-linejoin="round"/></svg>',
  next: '<svg viewBox="0 0 24 24"><path d="M9 4l8 8-8 8" stroke="currentColor" stroke-width="3.2" fill="none" stroke-linecap="round" stroke-linejoin="round"/></svg>',
  home: '<svg viewBox="0 0 24 24"><path d="M3 11.5L12 4l9 7.5V20a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z" fill="currentColor"/></svg>',
  close: '<svg viewBox="0 0 24 24"><path d="M6 6l12 12M18 6L6 18" stroke="currentColor" stroke-width="3.2" stroke-linecap="round"/></svg>',
  grid: '<svg viewBox="0 0 24 24"><rect x="3" y="3" width="8" height="8" rx="2" fill="currentColor"/><rect x="13" y="3" width="8" height="8" rx="2" fill="currentColor"/><rect x="3" y="13" width="8" height="8" rx="2" fill="currentColor"/><rect x="13" y="13" width="8" height="8" rx="2" fill="currentColor"/></svg>',
  gear: '<svg viewBox="0 0 24 24"><path fill="currentColor" d="M19.4 13a7.5 7.5 0 0 0 0-2l2.1-1.6-2-3.4-2.5 1a7 7 0 0 0-1.7-1L15 3.3h-4l-.4 2.7a7 7 0 0 0-1.7 1l-2.5-1-2 3.4L6.6 11a7.5 7.5 0 0 0 0 2l-2.1 1.6 2 3.4 2.5-1a7 7 0 0 0 1.7 1l.4 2.7h4l.4-2.7a7 7 0 0 0 1.7-1l2.5 1 2-3.4zM13 15.5a3.5 3.5 0 1 1 0-7 3.5 3.5 0 0 1 0 7z" transform="translate(-1 0)"/></svg>',
  hand: '<svg viewBox="0 0 24 24"><path fill="currentColor" d="M9 2.5a1.5 1.5 0 0 1 3 0V10h.5V4a1.5 1.5 0 0 1 3 0v6h.5V5.5a1.5 1.5 0 0 1 3 0V15a7 7 0 0 1-7 7h-1a6 6 0 0 1-5-2.7L2.6 14a1.6 1.6 0 0 1 2.5-2L7.5 14V4z" transform="translate(1 0)"/></svg>',
  mic: '<svg viewBox="0 0 24 24"><rect x="8.5" y="2.5" width="7" height="12" rx="3.5" fill="currentColor"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3.5M8.5 21.5h7" stroke="currentColor" stroke-width="2.2" fill="none" stroke-linecap="round"/></svg>',
  ear: '<svg viewBox="0 0 24 24"><path d="M7 9a5.5 5.5 0 0 1 11 0c0 3-2.5 4-3.2 6-.6 1.8-1.4 4.5-4 4.5A3 3 0 0 1 8 17" stroke="currentColor" stroke-width="2.4" fill="none" stroke-linecap="round"/><path d="M10.5 9.5a2 2 0 1 1 3.5 1.3" stroke="currentColor" stroke-width="2.2" fill="none" stroke-linecap="round"/></svg>',
  puzzle: '<svg viewBox="0 0 24 24"><path fill="currentColor" d="M10 3a2 2 0 0 1 2 2v1h4a1 1 0 0 1 1 1v4h1a2 2 0 1 1 0 4h-1v4a1 1 0 0 1-1 1h-4v-1a2 2 0 1 0-4 0v1H4a1 1 0 0 1-1-1v-4h1a2 2 0 1 0 0-4H3V7a1 1 0 0 1 1-1h4V5a2 2 0 0 1 2-2z"/></svg>',
  telugu: '<svg viewBox="0 0 24 24"><text x="12" y="17.5" text-anchor="middle" font-size="15" font-weight="800" fill="currentColor" font-family="Noto Sans Telugu, Telugu Sangam MN, Gautami, sans-serif">అ</text></svg>',
  pencil: '<svg viewBox="0 0 24 24"><path fill="currentColor" d="M15.5 3.5l5 5L9 20H4v-5z"/><path d="M13.5 5.5l5 5" stroke="#fff" stroke-width="1.6"/></svg>',
};

// ---------- boot ----------
let stage;
try { stage = new Stage($('#stage')); }
catch (e) {
  console.warn('3D unavailable', e); document.body.classList.add('no3d');
  stage = new Proxy({}, { get: (t, k) => (k in t ? t[k] : () => ({})), set: (t, k, v) => { t[k] = v; return true; } });
}
let screen = 'home', cur = Store.data.last || 0, activity = null, singAlong = true, lastLine = -1;

function applySettings() {
  setAudio('music', Store.setting('music')); setAudio('sfx', Store.setting('sfx'));
  Speech.prefs.voice = Store.setting('voice'); Speech.prefs.lang = Store.setting('lang');
}
applySettings();

function show(id) {
  screen = id;
  $$('.screen').forEach(s => s.classList.toggle('active', s.id === id));
  document.body.dataset.screen = id;
  stage.paused = id === 'map';
}
function updateStarCounts() { $$('.star-total').forEach(el => el.innerHTML = `${starSVG()}<span>${Store.total()}</span>`); }

// ---------- home ----------
function goHome() {
  stopEverything(); show('home'); stage.showHome(); stage.onPick = commonPick; updateStarCounts();
}
const greetings = { sitara: 0, akash: 0, pikku: 0 };
function commonPick(hit) {
  const who = hit === stage.sitara?.root ? 'sitara' : hit === stage.akash?.root ? 'akash' : hit === stage.pikku?.root ? 'pikku' : null;
  if (who) {
    const rig = stage[who]; rig.jump(1); if (who !== 'pikku') rig.wave(); else { SFX.trumpet(); setTimeout(() => SFX.giggle(), 350); stage.starBurst([rig.root.pos[0], 1.6, rig.root.pos[2]]); }
    if (who !== 'pikku') SFX.pop();
    if (greetings[who]++ % 2 === 0) Speech.both(CHARACTERS[who].hello); else Speech.say(CHARACTERS[who].hello.te, 'te-IN');
    return true;
  }
  const it = hit.item; if (!it) return false;
  if (it.kind === 'letter' && it.data) { stage.bounce(it); const i = LETTERS.findIndex(d => d.L === it.data.L); SFX.letterNote(i); Speech.say(it.data.L, 'en-letter', { rate: 0.8 }); return true; }
  return false;
}

// ---------- letter map ----------
function buildMap() {
  const grid = $('#grid'); grid.innerHTML = '';
  LETTERS.forEach((d, i) => {
    const b = document.createElement('button'); b.className = 'card'; b.style.setProperty('--c', d.color);
    const n = Store.count(d.L);
    b.innerHTML = `<span class="card-letter">${d.L}<small>${d.L.toLowerCase()}</small></span><span class="card-word">${d.word}</span><span class="card-te" lang="te">${d.te}</span><span class="card-stars">${Array.from({ length: 5 }, (_, k) => `<i class="${k < n ? 'on' : ''}">${starSVG(k < n ? '#ffcf3f' : '#ffffff55')}</i>`).join('')}</span>`;
    b.onclick = () => { SFX.letterNote(i); openLesson(i); };
    grid.appendChild(b);
  });
  updateStarCounts();
}
function goMap() { stopEverything(); buildMap(); show('map'); const c = $('#grid').children[cur]; c && c.scrollIntoView({ block: 'center' }); }

// ---------- lesson ----------
function openLesson(i, { quiet = false } = {}) {
  stopEverything();
  cur = (i + 26) % 26; Store.data.last = cur; Store.save();
  const d = LETTERS[cur];
  show('lesson'); stage.showLesson(cur); stage.onPick = lessonPick;
  Player.load(cur); Player.onEnd = onSongEnd; lastLine = -1;
  document.documentElement.style.setProperty('--lesson', d.color);
  $('#lessonTitle').innerHTML = `<b>${d.L}</b><span>${d.L.toLowerCase()}</span>`;
  $('#wordBig').innerHTML = `<b style="color:${d.color}">${d.L}</b> <i>for</i> <span>${d.word}</span>`;
  $('#wordTe').innerHTML = `<span lang="te" class="te">${d.te}</span><span class="tr">${d.tr}</span>`;
  $('#letterSay').innerHTML = `<span class="chip">${d.L} = “${d.say}”</span><span class="chip" lang="te">${d.L} = ${d.teName}</span>`;
  $('#rhymeLines').innerHTML = d.rhyme.map((l, k) => `<p lang="te" data-k="${k}">${l}</p>`).join('');
  $('#rhymeDone').classList.toggle('on', !!Store.data.songs[d.L]);
  renderActs(); updatePlayBtn();
  if (!quiet) setTimeout(() => sayLetterWord(), 350);
}
async function sayLetterWord() {
  const d = LETTERS[cur];
  await Speech.say(`${d.L}. ${d.L} for ${d.word}`, 'en-letter', { rate: 0.8 });
  await Speech.say(d.te, 'te-IN', { interrupt: false });
}
function lessonPick(hit) {
  if (commonPick(hit) && hit.item?.kind !== 'letter') return;
  const it = hit.item; if (!it) return;
  const d = LETTERS[cur];
  if (it.kind === 'letter') { stage.cheer(); }
  if (it.kind === 'object') { stage.wiggle(it); SFX.sparkle(); stage.starBurst([1.1, 2.8, 1.2]); Speech.say(d.word, 'en-letter').then(() => Speech.say(d.te, 'te-IN', { interrupt: false })); }
}
function renderActs() {
  const d = LETTERS[cur], st = Store.starsFor(d.L);
  $('#acts').innerHTML = ACTIVITIES.map(a => `<button class="act ${st[a.id] ? 'done' : ''}" data-act="${a.id}"><span class="act-ic">${ICON[a.icon]}</span><span class="act-t">${a.title}</span>${st[a.id] ? `<span class="act-star">${starSVG()}</span>` : ''}</button>`).join('');
  $$('#acts .act').forEach(b => b.onclick = () => { SFX.pop(); startActivity(b.dataset.act); });
  $('#lessonStars').innerHTML = Array.from({ length: 5 }, (_, k) => starSVG(k < Store.count(d.L) ? '#ffcf3f' : '#ffffff66')).join('');
}
function updatePlayBtn() { $('#playPause').innerHTML = Player.playing ? ICON.pause : ICON.play; $('#playPause').classList.toggle('playing', Player.playing); }
function onSongEnd() {
  updatePlayBtn(); stage.beat = null; $$('#rhymeLines p').forEach(p => p.classList.remove('on'));
  const d = LETTERS[cur]; Store.songDone(d.L); $('#rhymeDone').classList.add('on'); SFX.sparkle(); stage.cheer();
}
function stopEverything() {
  Player.stop(); Speech.stop(); stage.beat = null; updatePlayBtn?.();
  if (activity?.cleanup) activity.cleanup(); activity = null;
  $('#trace').hidden = true; $('#choices').innerHTML = ''; $('#actFoot').innerHTML = '';
}

// karaoke + dancing
function frame() {
  if (screen === 'lesson' && Player.playing) {
    const b = Player.beat(), s = Player.song; stage.beat = b;
    const line = Math.floor((b - s.intro) / s.lineBeats);
    if (line !== lastLine) {
      lastLine = line;
      $$('#rhymeLines p').forEach(p => p.classList.toggle('on', +p.dataset.k === line));
      if (singAlong && line >= 0 && line < 4) Speech.say(LETTERS[cur].rhyme[line], 'te-IN', { rate: 1.0, pitch: 1.45 });
    }
  }
  requestAnimationFrame(frame);
}
requestAnimationFrame(frame);

// ---------- activities ----------
const pickOthers = (n, avoid) => { const pool = LETTERS.map((_, i) => i).filter(i => i !== avoid); const out = []; while (out.length < n) { const k = pool.splice(Math.floor(Math.random() * pool.length), 1)[0]; out.push(k); } return out; };
const shuffle = a => { for (let i = a.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [a[i], a[j]] = [a[j], a[i]]; } return a; };

const PROMPTS = {
  touch: d => ({ en: `Touch the letter ${d.L}!`, te: `${d.L} అక్షరాన్ని తాకండి!` }),
  match: d => ({ en: `Which one starts with ${d.L}?`, te: `${d.L} తో మొదలయ్యేది ఏది?` }),
  telugu: d => ({ en: `${d.word} in Telugu?`, te: 'సరైన తెలుగు పదాన్ని ఎంచుకోండి!' }),
  listen: d => ({ en: `Listen and say: ${d.L} for ${d.word}!`, te: 'విని, మళ్ళీ చెప్పండి!' }),
  trace: d => ({ en: `Trace the letter ${d.L} with your finger!`, te: `వేలితో ${d.L} రాయండి!` }),
};

function startActivity(id) {
  stopEverything();
  const d = LETTERS[cur]; activity = { id, busy: false };
  show('activity'); document.body.dataset.act = id;
  const pr = PROMPTS[id](d);
  $('#actPrompt').innerHTML = `<b>${pr.en}</b><span lang="te">${pr.te}</span>`;
  $('#actSpeak').onclick = () => Speech.both(pr);
  $('#actStars').innerHTML = `${starSVG()}<span>${Store.count(d.L)}/5</span>`;
  setTimeout(() => Speech.both(pr), 300);

  if (id === 'touch') {
    const opts = shuffle([cur, ...pickOthers(2, cur)]);
    stage.showChoices(opts.map(i => ({ node: makeLetter(LETTERS[i].L, LETTERS[i].color), scale: 0.95, data: { ok: i === cur, i } })));
    stage.onPick = hit => { if (commonPick(hit)) return; const it = hit.item; if (it?.kind === 'choice') judge(it.data.ok, it); };
  }
  if (id === 'match') {
    const opts = shuffle([cur, ...pickOthers(2, cur)]);
    stage.showChoices(opts.map(i => ({ node: makeObject(LETTERS[i].L), scale: 0.9, data: { ok: i === cur, i } })), { header: { node: makeLetter(d.L, d.color), scale: 0.8 }, y: 2.4 });
    stage.onPick = hit => { if (commonPick(hit)) return; const it = hit.item; if (it?.kind === 'choice') { Speech.say(LETTERS[it.data.i].word, 'en-letter'); judge(it.data.ok, it); } };
  }
  if (id === 'telugu') {
    const obj = stage.showSingle(makeObject(d.L), 1.3);
    stage.onPick = hit => { if (commonPick(hit)) return; if (hit.item === obj) { stage.wiggle(obj); Speech.say(d.word, 'en-letter'); } };
    const opts = shuffle([cur, ...pickOthers(2, cur)]);
    $('#choices').innerHTML = opts.map(i => `<button class="te-choice" data-i="${i}"><span lang="te">${LETTERS[i].te}</span><small>${LETTERS[i].tr}</small></button>`).join('');
    $$('#choices .te-choice').forEach(b => b.onclick = () => {
      const i = +b.dataset.i; Speech.say(LETTERS[i].te, 'te-IN');
      if (judge(i === cur, null)) b.classList.add('right'); else { b.classList.add('wrong'); setTimeout(() => b.classList.remove('wrong'), 600); }
    });
  }
  if (id === 'listen') {
    stage.showLesson(cur); stage.onPick = lessonPick;
    $('#actFoot').innerHTML = `<button class="round-xl ear" id="hearBtn">${ICON.ear}<span>Listen</span></button><button class="round-xl mic" id="micBtn"><span class="ring"></span>${ICON.mic}<span>Your turn!</span></button>`;
    $('#hearBtn').onclick = () => { SFX.pop(); sayLetterWord(); };
    $('#micBtn').onclick = () => listenForVoice($('#micBtn'));
  }
  if (id === 'trace') {
    stage.showCharsOnly(); stage.onPick = commonPick;
    const c = $('#trace'); c.hidden = false;
    const tr = startTrace(c, d.L, d.color, () => judge(true, null));
    $('#actFoot').innerHTML = `<button class="pill" id="traceClear">${ICON.replay}<span>Again</span></button>`;
    $('#traceClear').onclick = () => tr.clear();
    activity.cleanup = () => tr.stop();
  }
}

function judge(ok, item) {
  if (!activity || activity.busy) return false;
  if (!ok) {
    SFX.wrong(); stage.shake(item); Speech.both(TRY_AGAIN); stage.pikku?.jump?.(0.4);
    return false;
  }
  activity.busy = true;
  const d = LETTERS[cur], id = activity.id;
  if (item) { stage.bounce(item); }
  celebrate();
  const isNew = Store.award(d.L, id);
  if (isNew) setTimeout(() => flyStar($('#actStars')), 200);
  setTimeout(() => { $('#actStars').innerHTML = `${starSVG()}<span>${Store.count(d.L)}/5</span>`; updateStarCounts(); }, 1700);
  setTimeout(() => { if (activity && activity.id === id) { const allDone = Store.count(d.L) === 5; openLesson(cur, { quiet: true }); if (allDone && isNew) bigFinish(); } }, 3000);
  return true;
}
function celebrate() {
  const p = PRAISE[Math.floor(Math.random() * PRAISE.length)];
  SFX.cheer(); confetti($('#confetti')); stage.cheer(); stage.starBurst([0, 3, 1]);
  const el = $('#praise'); el.innerHTML = `<b>${p.en}</b><span lang="te">${p.te}</span>`; el.classList.remove('show'); void el.offsetWidth; el.classList.add('show');
  setTimeout(() => Speech.both(p), 350);
}
function bigFinish() {
  const d = LETTERS[cur];
  setTimeout(() => { confetti($('#confetti'), 3000); SFX.cheer(); stage.cheer(); Speech.both({ en: `You finished letter ${d.L}! Five stars!`, te: `${d.L} అక్షరం పూర్తయింది! ఐదు నక్షత్రాలు!` }); }, 500);
}

// Listen & repeat: detect the child's voice with the microphone level (works without internet).
async function listenForVoice(btn) {
  if (btn.classList.contains('listening')) return;
  SFX.pop();
  let stream;
  try {
    stream = await navigator.mediaDevices.getUserMedia({ audio: { echoCancellation: true, noiseSuppression: true } });
  } catch (e) {
    // no microphone permission → let a grown-up confirm
    btn.innerHTML = `${ICON.hand}<span>I said it!</span>`; btn.onclick = () => judge(true, null);
    Speech.both({ en: 'Say it out loud, then tap the button!', te: 'గట్టిగా చెప్పి, బటన్ నొక్కండి!' });
    return;
  }
  Speech.stop();
  const ac = audioReady(), src = ac.createMediaStreamSource(stream), an = ac.createAnalyser(); an.fftSize = 1024; src.connect(an);
  const buf = new Float32Array(an.fftSize); let voiced = 0, t0 = performance.now(), noise = 0, n = 0;
  btn.classList.add('listening');
  const ring = btn.querySelector('.ring');
  const finish = ok => { btn.classList.remove('listening'); stream.getTracks().forEach(t => t.stop()); src.disconnect(); if (ring) ring.style.transform = ''; if (ok) judge(true, null); else Speech.both({ en: 'I could not hear you. Try again!', te: 'వినిపించలేదు. మళ్ళీ చెప్పు!' }); };
  activity.cleanup = () => { try { stream.getTracks().forEach(t => t.stop()); } catch (e) { /* ignore */ } };
  (function loop() {
    if (!activity || activity.id !== 'listen') { stream.getTracks().forEach(t => t.stop()); return; }
    an.getFloatTimeDomainData(buf); let s = 0; for (const v of buf) s += v * v; const rms = Math.sqrt(s / buf.length);
    const el = performance.now() - t0;
    if (el < 400) { noise += rms; n++; } else {
      const floor = n ? noise / n : 0.01;
      if (rms > Math.max(0.03, floor * 3)) voiced += 16;
      if (ring) ring.style.transform = `scale(${1 + Math.min(0.6, rms * 8)})`;
    }
    if (voiced > 450) return finish(true);
    if (el > 6000) return finish(false);
    requestAnimationFrame(loop);
  })();
}

// ---------- grown-ups corner (press and hold) ----------
function setupParents() {
  const btn = $('#parentBtn'); let timer = null;
  const start = e => { e.preventDefault(); btn.classList.add('holding'); timer = setTimeout(() => { btn.classList.remove('holding'); openParents(); }, 1500); };
  const cancel = () => { clearTimeout(timer); btn.classList.remove('holding'); };
  btn.addEventListener('pointerdown', start); ['pointerup', 'pointerleave', 'pointercancel'].forEach(ev => btn.addEventListener(ev, cancel));
  $('#pClose').onclick = () => $('#parents').close();
  for (const k of ['music', 'sfx', 'voice']) { const el = $('#p_' + k); el.checked = Store.setting(k); el.onchange = () => { Store.setting(k, el.checked); applySettings(); }; }
  const lang = $('#p_lang'); lang.value = Store.setting('lang'); lang.onchange = () => { Store.setting('lang', lang.value); applySettings(); };
  $('#pReset').onclick = () => { if (confirm('Reset all stars and progress?')) { Store.reset(); updateStarCounts(); alert('Progress reset.'); } };
}
async function openParents() {
  $('#pStats').textContent = `${Store.total()} of 130 stars · ${Object.keys(Store.data.songs).length} of 26 rhymes heard`;
  $('#pVoice').textContent = Speech.hasTelugu() ? 'Telugu voice: available ✓' : 'Telugu voice: not installed on this device. Install “Telugu” in the phone’s text-to-speech settings so rhymes and words are spoken. Lyrics are still shown.';
  let off = 'Offline: not available in this browser';
  if ('serviceWorker' in navigator) { const r = await navigator.serviceWorker.getRegistration(); off = r?.active ? 'Offline: all 26 lessons are saved on this device ✓' : 'Offline: saving lessons…'; }
  if (window.Capacitor?.isNativePlatform?.()) off = 'Offline: all 26 lessons are built into the app ✓';
  $('#pOffline').textContent = off;
  $('#parents').showModal();
}

// ---------- wiring ----------
function wire() {
  // inject icons
  $$('[data-icon]').forEach(el => el.insertAdjacentHTML('afterbegin', ICON[el.dataset.icon]));
  $('#playBtn').onclick = () => { SFX.pop(); goMap(); };
  $$('[data-go="home"]').forEach(b => b.onclick = () => { SFX.pop(); goHome(); });
  $$('[data-go="map"]').forEach(b => b.onclick = () => { SFX.pop(); goMap(); });
  $('#prevL').onclick = () => { SFX.pop(); openLesson(cur - 1); };
  $('#nextL').onclick = () => { SFX.pop(); openLesson(cur + 1); };
  $('#actClose').onclick = () => { SFX.pop(); openLesson(cur, { quiet: true }); };
  $('#sayWord').onclick = () => { SFX.pop(); const it = stage.letter; stage.bounce(it); stage.wiggle(stage.object); sayLetterWord(); };
  $('#playPause').onclick = () => {
    audioReady(); Speech.stop();
    if (Player.playing) { Player.pause(); stage.beat = null; } else { Player.play(); lastLine = -1; }
    updatePlayBtn();
  };
  $('#replay').onclick = () => { audioReady(); Speech.stop(); Player.replay(); lastLine = -1; updatePlayBtn(); };
  const sing = $('#singAlong'); sing.onclick = () => { singAlong = !singAlong; sing.classList.toggle('off', !singAlong); if (!singAlong) Speech.stop(); };
  setupParents();
  // first tap unlocks audio + speech (required on iOS / Android)
  $('#start').onclick = () => {
    audioReady(); SFX.sparkle(); $('#gate').classList.add('gone'); setTimeout(() => $('#gate').remove(), 600);
    goHome(); setTimeout(() => { stage.sitara?.wave?.(); Speech.both({ en: 'Welcome to Akshara Thota!', te: 'అక్షర తోటకు స్వాగతం!' }); }, 500);
  };
  updateStarCounts();
  if (stage.showHome) { stage.showHome(); stage.onPick = commonPick; }
}
wire();

if ('serviceWorker' in navigator && location.protocol.startsWith('http')) navigator.serviceWorker.register('./sw.js').catch(() => {});
document.addEventListener('visibilitychange', () => { if (document.hidden && Player.playing) { Player.pause(); updatePlayBtn(); } });
