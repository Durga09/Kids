// Progress + settings, kept on the device (works offline).
const KEY = 'akshara-thota-v1';
const blank = () => ({ stars: {}, songs: {}, settings: { music: true, sfx: true, voice: true, lang: 'both' }, last: 0 });

export const Store = {
  data: (() => { try { return { ...blank(), ...JSON.parse(localStorage.getItem(KEY) || '{}') }; } catch (e) { return blank(); } })(),
  save() { try { localStorage.setItem(KEY, JSON.stringify(this.data)); } catch (e) { /* storage full or blocked */ } },
  starsFor(L) { return this.data.stars[L] || {}; },
  count(L) { return Object.values(this.starsFor(L)).filter(Boolean).length; },
  total() { return Object.keys(this.data.stars).reduce((s, L) => s + this.count(L), 0); },
  award(L, activity) { const s = (this.data.stars[L] ||= {}); const isNew = !s[activity]; s[activity] = true; this.save(); return isNew; },
  songDone(L) { this.data.songs[L] = true; this.save(); },
  setting(k, v) { if (v === undefined) return this.data.settings[k]; this.data.settings[k] = v; this.save(); },
  reset() { const st = this.data.settings; this.data = blank(); this.data.settings = st; this.save(); },
};
