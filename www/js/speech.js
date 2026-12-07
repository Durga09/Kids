// Text-to-speech for English + Telugu. Uses the native Capacitor TTS plugin inside the
// Android/iOS app (WebViews lack speechSynthesis), and the Web Speech API in browsers.

const native = () => window.Capacitor?.Plugins?.TextToSpeech;
let voices = [];
const prefs = { voice: true, lang: 'both' }; // both | en | te

function loadVoices() { if ('speechSynthesis' in window) voices = speechSynthesis.getVoices(); }
if ('speechSynthesis' in window) { loadVoices(); speechSynthesis.onvoiceschanged = loadVoices; }

function pick(lang) {
  const want = lang.toLowerCase();
  return voices.find(v => v.lang.toLowerCase().replace('_', '-') === want) || voices.find(v => v.lang.toLowerCase().startsWith(want.slice(0, 2)));
}

export const Speech = {
  prefs,
  hasTelugu() { return !!native() || !!pick('te-IN'); },
  available() { return !!native() || 'speechSynthesis' in window; },
  stop() { try { native()?.stop(); } catch (e) { /* ignore */ } if ('speechSynthesis' in window) speechSynthesis.cancel(); },
  // Speak one phrase. Resolves when finished (or after a safety timeout).
  say(text, lang = 'en-IN', { rate = 0.9, pitch = 1.3, interrupt = true } = {}) {
    if (!prefs.voice || !text) return Promise.resolve();
    const isTe = lang.startsWith('te');
    if (isTe && prefs.lang === 'en') return Promise.resolve();
    if (!isTe && prefs.lang === 'te' && lang !== 'en-letter') return Promise.resolve();
    if (lang === 'en-letter') lang = 'en-IN';
    const timeout = new Promise(r => setTimeout(r, 1200 + text.length * 110));
    const n = native();
    if (n) return Promise.race([n.speak({ text, lang, rate, pitch, volume: 1, category: 'playback' }).catch(() => {}), timeout]);
    if (!('speechSynthesis' in window)) return Promise.resolve();
    if (interrupt) speechSynthesis.cancel();
    const v = pick(lang);
    if (isTe && !v) return Promise.resolve(); // no Telugu voice installed: stay silent instead of mispronouncing
    return Promise.race([new Promise(res => {
      const u = new SpeechSynthesisUtterance(text);
      u.lang = lang; if (v) u.voice = v; u.rate = rate; u.pitch = pitch;
      u.onend = res; u.onerror = res; speechSynthesis.speak(u);
    }), timeout]);
  },
  async both(o, opts) { await this.say(o.en, 'en-IN', opts); await this.say(o.te, 'te-IN', { ...opts, interrupt: false }); },
};
