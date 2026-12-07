# Akshara Thota · అక్షర తోట (Letter Garden)

An original 3D A–Z learning app for children aged 2–6: English letters, English pronunciation, Telugu words, and an original Telugu rhyme for every letter. Built for Android and iOS phones in portrait.

## What's inside

| Area | Details |
|---|---|
| Characters | **Sitara** (సితార): a curious girl in a pink pattu langa with jasmine in her braid, who loves singing. **Akash** (ఆకాష్): an energetic boy with spiky hair and a star badge. **Pikku** (పిక్కు): a shy sky-blue baby elephant mascot with a golden bell. All are modelled in code (`www/js/characters.js`), blink, dance to the music, jump and wave when tapped. |
| 26 lessons | A giant 3D tube letter + an animated 3D object (Apple, Ball, Coconut, Drum (dappu), Egg, Fish, Grapes, House, Ice cream, Jasmine, Kite, Lamp (deepam), Mango, Nest, Orange, Pot (kunda), Queen's crown, Rainbow, Sun, Tree, Umbrella, Veena, Watermelon, Xylophone, Yo-yo, Zebra). Shows the English word, the letter's sound ("ay") and its Telugu spelling (ఏ), the Telugu word + transliteration. |
| Rhymes | 26 original 4-line Telugu rhymes (`www/js/data.js`) with karaoke highlighting. |
| Music | Composed from a per-letter seed in **Mohanam** (pentatonic raga), so each letter has its own melody, key and tempo. Played by synthesized flute, veena-style pluck or marimba, with mridangam-like drums, manjira bells and a tanpura-like drone (`www/js/audio.js`). No recordings are used. Play, pause and replay controls. |
| Activities | Touch the correct letter · Listen & say (detects the child's voice level via the mic) · Match object to letter · Pick the Telugu word · Finger tracing. Each one earns a star (5 per letter, 130 total) with confetti, a flying star and cheering characters. |
| Offline | Everything is generated from about 150 KB of code. No images, models or audio files are downloaded. A service worker caches the app for offline use, and the native apps bundle it. |
| Grown-ups corner | Press and hold the gear for 1.5 s to reach music, sound effects, voice and language (English + Telugu / English / Telugu) settings, Telugu-voice status, offline status and progress reset. |

## Run it now (no installs)

```powershell
powershell -ExecutionPolicy Bypass -File serve.ps1
```
Open http://localhost:8080 and switch the browser to a phone-sized view. To install it on a phone as an app (PWA), host the `www` folder on any HTTPS host and use "Add to Home screen".

## Build the Android / iOS apps

You need Node.js 20+. Android also needs Android Studio. iOS needs a Mac with Xcode.

```powershell
npm install
```
```powershell
npm run android
```
```bash
npm run ios   # on a Mac
```

After `cap add`, add the microphone permission for the "Say it" activity:
- **Android** `android/app/src/main/AndroidManifest.xml`: `<uses-permission android:name="android.permission.RECORD_AUDIO" />` and `MODIFY_AUDIO_SETTINGS`
- **iOS** `ios/App/App/Info.plist`: `NSMicrophoneUsageDescription` = "So your child can say the letters out loud."

Lock orientation to portrait in Android Studio (`android:screenOrientation="portrait"`) and in Xcode (Deployment Info). Generate PNG app icons from `www/icons/icon.svg`, for example with `npx @capacitor/assets generate`.

## Honest limitations / next steps for a store release

- **Singing voice:** the rhymes are *spoken* in Telugu by the phone's text-to-speech over the original melody. That is not true child singing. For real singing, record child singers performing the 26 rhymes over these melodies, then swap the TTS line in `main.js` (`frame()`) for audio playback.
- **Telugu TTS** needs the Telugu voice installed on the device. Google TTS on Android has one, and on iOS it is available as a downloadable voice. Without it, lyrics are still shown but not spoken. The app tells parents this in the grown-ups corner.
- **3D models** are stylized low-poly models built from primitives. They are fast on low-end phones and fully original. A studio release could replace them with artist-made glTF models with the same names and layout.
- **Review the Telugu text** with a native-speaking early-years teacher before release.
- The mic-based "Say it" check detects that the child spoke, not *what* they said. That is deliberately forgiving for ages 2–6.

## Files

```
www/index.html         screens (home, A–Z map, lesson, activity, grown-ups)
www/css/app.css        visual identity, large touch targets, safe areas
www/js/engine.js       tiny WebGL toon renderer + geometry builders (no libraries)
www/js/characters.js   Sitara, Akash, Pikku + animation rigs
www/js/objects.js      26 alphabet objects, 3D tube letters, island scenery
www/js/stage.js        3D layouts, taps, celebrations
www/js/data.js         letters, stroke paths, Telugu words, rhymes
www/js/audio.js        composer, instruments, song player, sound effects
www/js/speech.js       English/Telugu TTS (native plugin or Web Speech)
www/js/trace.js        finger tracing
www/js/main.js         app flow, activities, rewards
www/sw.js              offline cache
```
