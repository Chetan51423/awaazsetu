// Browser speech layer: works without any API key (Chrome / Android Chrome / Edge).
export const LOCALES = { mr: 'mr-IN', hi: 'hi-IN', en: 'en-IN' };

const SR = typeof window !== 'undefined' && (window.SpeechRecognition || window.webkitSpeechRecognition);
export const canListen = !!SR;
export const canSpeak = typeof window !== 'undefined' && 'speechSynthesis' in window;

/** Listen once. onInterim(text) streams partial text; resolves {text, confidence}. */
export function listen(lang, onInterim) {
  return new Promise((resolve, reject) => {
    if (!SR) return reject(new Error('unsupported'));
    const rec = new SR();
    rec.lang = LOCALES[lang] || 'mr-IN';
    rec.interimResults = true;
    rec.maxAlternatives = 5; // n-best list: backend picks the hypothesis that fits the question
    let finalText = '', confidence = 0, alternatives = [];
    rec.onresult = (e) => {
      let interim = '';
      for (let i = e.resultIndex; i < e.results.length; i++) {
        const r = e.results[i];
        if (r.isFinal) {
          finalText += r[0].transcript; confidence = r[0].confidence;
          alternatives = Array.from(r).slice(1).map((x) => x.transcript);
        }
        else interim += r[0].transcript;
      }
      onInterim?.(finalText + interim);
    };
    rec.onerror = (e) => (e.error === 'no-speech' ? resolve({ text: '', confidence: 0, alternatives: [] }) : reject(new Error(e.error)));
    rec.onend = () => resolve({ text: finalText.trim(), confidence, alternatives });
    rec.start();
    listen.stop = () => rec.stop();
  });
}

function pickVoice(lang) {
  const voices = window.speechSynthesis.getVoices();
  const want = LOCALES[lang];
  return voices.find((v) => v.lang === want)
    || voices.find((v) => v.lang?.startsWith(lang))
    // Marathi voices are rare: Hindi voice reads Devanagari well.
    || (lang === 'mr' && voices.find((v) => v.lang === 'hi-IN'))
    || voices.find((v) => v.lang === 'en-IN');
}

/** Speak text; resolves when finished. */
export function speak(text, lang) {
  return new Promise((resolve) => {
    if (!canSpeak || !text) return resolve();
    window.speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text);
    u.lang = LOCALES[lang];
    const v = pickVoice(lang);
    if (v) u.voice = v;
    u.rate = 0.92; // slightly slower for elderly users
    u.onend = resolve;
    u.onerror = resolve;
    window.speechSynthesis.speak(u);
  });
}

export function stopSpeaking() { if (canSpeak) window.speechSynthesis.cancel(); }

if (canSpeak) window.speechSynthesis.onvoiceschanged = () => window.speechSynthesis.getVoices();
