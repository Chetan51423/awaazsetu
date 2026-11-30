import { useEffect, useRef, useState } from 'react';
import { listen, speak, stopSpeaking, canListen } from './voice.js';
import { recordUtterance, stopRecording, canRecord } from './recorder.js';

const UI = {
  mr: { tap: 'बोलण्यासाठी दाबा', listening: 'ऐकत आहे…', thinking: 'समजून घेत आहे…', speaking: 'बोलत आहे…',
        type: 'किंवा इथे लिहा / Wispr Flow ने बोला', send: 'पाठवा', restart: 'पुन्हा सुरू', track: 'तक्रार स्थिती',
        draft: 'तक्रारीची माहिती', letter: 'तयार तक्रार पत्र', print: 'प्रिंट / PDF', offline: 'इंटरनेट नाही – तुमची माहिती जतन केली आहे',
        noMic: 'या ब्राउझरमध्ये माईक चालत नाही. Chrome वापरा किंवा खाली लिहा.', channels: 'अधिकृत मार्ग', sim: 'डेमो – सरकारकडे पाठवलेले नाही' },
  hi: { tap: 'बोलने के लिए दबाइए', listening: 'सुन रहा हूँ…', thinking: 'समझ रहा हूँ…', speaking: 'बोल रहा हूँ…',
        type: 'या यहाँ लिखें / Wispr Flow से बोलें', send: 'भेजें', restart: 'फिर से शुरू', track: 'शिकायत स्थिति',
        draft: 'शिकायत की जानकारी', letter: 'तैयार शिकायत पत्र', print: 'प्रिंट / PDF', offline: 'इंटरनेट नहीं – आपकी जानकारी सुरक्षित है',
        noMic: 'इस ब्राउज़र में माइक नहीं चलता. Chrome इस्तेमाल करें या नीचे लिखें.', channels: 'आधिकारिक रास्ते', sim: 'डेमो – सरकार को नहीं भेजा गया' },
  en: { tap: 'Tap to speak', listening: 'Listening…', thinking: 'Understanding…', speaking: 'Speaking…',
        type: 'Or type here / dictate with Wispr Flow', send: 'Send', restart: 'Restart', track: 'Complaint status',
        draft: 'Complaint details', letter: 'Prepared complaint letter', print: 'Print / PDF', offline: 'No internet – your progress is saved',
        noMic: 'Mic not supported in this browser. Use Chrome or type below.', channels: 'Official channels', sim: 'Demo – not sent to government' },
};
const FIELD_LABEL = {
  NAME: ['नाव', 'नाम', 'Name'], DISTRICT: ['जिल्हा', 'ज़िला', 'District'], VILLAGE: ['गाव', 'गाँव', 'Village'],
  SHOP: ['दुकान', 'दुकान', 'Shop'], DURATION: ['कालावधी', 'अवधि', 'Duration'], CARD: ['कार्ड (शेवटचे ४)', 'कार्ड (आखिरी 4)', 'Card (last 4)'],
};
const LI = { mr: 0, hi: 1, en: 2 };
const STORE = 'awaazsetu-state-v1';

async function api(path, body) {
  const res = await fetch('/api' + path, body
    ? { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) } : undefined);
  if (!res.ok) throw new Error('HTTP ' + res.status);
  return res.json();
}

export default function App() {
  const saved = JSON.parse(localStorage.getItem(STORE) || 'null');
  const [lang, setLang] = useState(saved?.lang || null);
  const [sessionId, setSessionId] = useState(saved?.sessionId || null);
  const [log, setLog] = useState(saved?.log || []);
  const [draft, setDraft] = useState(saved?.draft || {});
  const [issue, setIssue] = useState(saved?.issue || null);
  const [complaint, setComplaint] = useState(null);
  const [mode, setMode] = useState('idle'); // idle | listening | thinking | speaking
  const [interim, setInterim] = useState('');
  const [typed, setTyped] = useState('');
  const [online, setOnline] = useState(navigator.onLine);
  const [pending, setPending] = useState(saved?.pending || null);
  const [health, setHealth] = useState(null);
  const [channels, setChannels] = useState([]);
  const [handsFree, setHandsFree] = useState(true);
  const [engine, setEngine] = useState('browser'); // 'wispr' when the server has a Wispr Flow key
  const [level, setLevel] = useState(0);
  const [sttInfo, setSttInfo] = useState('');
  const lastBot = useRef('');
  const engineRef = useRef('browser');
  const logEnd = useRef(null);
  const sid = useRef(saved?.sessionId || null); // avoids stale session id inside async voice loop
  const t = UI[lang || 'mr'];

  useEffect(() => {
    api('/health').then((h) => { setHealth(h); if (h.wispr && canRecord) { setEngine('wispr'); engineRef.current = 'wispr'; } }).catch(() => setHealth({ llm: 'backend not reachable' }));
    api('/channels').then(setChannels).catch(() => {});
    const on = () => setOnline(true), off = () => setOnline(false);
    window.addEventListener('online', on); window.addEventListener('offline', off);
    return () => { window.removeEventListener('online', on); window.removeEventListener('offline', off); };
  }, []);

  // Persist progress locally so a dropped connection never loses the citizen's answers.
  useEffect(() => {
    localStorage.setItem(STORE, JSON.stringify({ lang, sessionId, log: log.slice(-30), draft, issue, pending }));
  }, [lang, sessionId, log, draft, issue, pending]);

  useEffect(() => { logEnd.current?.scrollIntoView({ behavior: 'smooth' }); }, [log, interim]);

  // Resume the turn that was spoken while offline.
  useEffect(() => { if (online && pending) { const p = pending; setPending(null); send(p.text, p.confidence); } }, [online]);

  const add = (who, text) => { if (who === 'bot') lastBot.current = text; setLog((l) => [...l, { who, text }]); };
  const switchEngine = (e) => { engineRef.current = e; setEngine(e); };

  async function botSay(r, autoListen = true) {
    sid.current = r.sessionId; setSessionId(r.sessionId); setDraft(r.draft || {}); setIssue(r.issue);
    if (r.complaint) setComplaint(r.complaint);
    add('bot', r.say);
    setMode('speaking');
    await speak(r.say, lang);
    setMode('idle');
    if (autoListen && handsFree && r.listen && (canListen || canRecord)) startListening();
  }

  async function choose(l) {
    setLang(l); setLog([]); setDraft({}); setComplaint(null); setIssue(null);
    try {
      const r = await api('/session', { lang: l });
      sid.current = r.sessionId; setSessionId(r.sessionId); add('bot', r.say); setMode('speaking');
      await speak(r.say, l); setMode('idle');
    } catch { add('bot', 'Server not reachable. Please retry.'); }
  }

  async function send(text, confidence = null, alternatives = []) {
    if (text) add('me', text);
    if (!navigator.onLine) { setPending({ text, confidence }); add('bot', t.offline); return; }
    setMode('thinking');
    try {
      const r = await api('/turn', { sessionId: sid.current, lang, text, confidence, alternatives });
      await botSay(r);
    } catch {
      setMode('idle'); setPending({ text, confidence });
      add('bot', lang === 'en' ? 'Service is temporarily unavailable. I will retry when it is back.' : t.offline);
    }
  }

  // Primary path: Wispr Flow API (16 kHz WAV -> /api/stt -> Wispr). Fallback: browser speech.
  async function listenWispr() {
    stopSpeaking(); setInterim(''); setMode('listening');
    try {
      const rec = await recordUtterance({ onLevel: setLevel });
      setLevel(0);
      if (!rec.heardSpeech) { setMode('idle'); return send('', 0); } // triggers "please repeat"
      setMode('thinking'); setInterim('⚡ Wispr Flow…');
      const t0 = performance.now();
      const r = await api('/stt', { audio: rec.base64, lang, question: lastBot.current, sessionId: sid.current });
      setSttInfo(`Wispr Flow • ${r.detectedLanguage || lang} • ${Math.round(performance.now() - t0)} ms`);
      setInterim('');
      await send(r.text, null);
    } catch (e) {
      setLevel(0); setInterim(''); setMode('idle');
      if (e.name === 'NotAllowedError') return add('bot', 'Microphone permission denied.');
      add('bot', 'Wispr Flow unavailable – switching to browser speech.');
      switchEngine('browser');
      if (canListen) startListening();
    }
  }

  async function startListening() {
    if (mode === 'listening') { listen.stop?.(); stopRecording(); return; }
    if (engineRef.current === 'wispr' && canRecord) return listenWispr();
    stopSpeaking(); setInterim(''); setMode('listening'); setSttInfo('Browser speech');
    try {
      const { text, confidence, alternatives } = await listen(lang, setInterim);
      setInterim('');
      await send(text, confidence, alternatives);
    } catch (e) {
      setMode('idle'); setInterim('');
      if (e.message === 'not-allowed') add('bot', 'Microphone permission denied.');
    }
  }

  function submitTyped(e) { e.preventDefault(); if (typed.trim()) { send(typed.trim(), null); setTyped(''); } }
  function restart() { setComplaint(null); send(lang === 'mr' ? 'पुन्हा सुरू' : lang === 'hi' ? 'फिर से शुरू' : 'restart'); }
  function track() { setComplaint(null); send(lang === 'mr' ? 'तक्रार स्थिती' : lang === 'hi' ? 'शिकायत स्थिति' : 'complaint status'); }

  if (!lang) {
    return (
      <main className="app center">
        <h1 className="logo">🎙️ AwaazSetu</h1>
        <p className="tag">बोला • बोलिए • Speak</p>
        <div className="langs">
          <button onClick={() => choose('mr')}>मराठी</button>
          <button onClick={() => choose('hi')}>हिंदी</button>
          <button onClick={() => choose('en')}>English</button>
        </div>
        <p className="muted">रेशन (PDS) तक्रार आवाजाने • Ration grievance by voice</p>
      </main>
    );
  }

  return (
    <main className="app">
      <header>
        <strong>🎙️ AwaazSetu</strong>
        <select value={lang} onChange={(e) => choose(e.target.value)} aria-label="language">
          <option value="mr">मराठी</option><option value="hi">हिंदी</option><option value="en">English</option>
        </select>
      </header>
      {!online && <div className="banner warn">{t.offline}</div>}
      {health && (
        <div className="engines">
          <button className={'chip ' + (engine === 'wispr' ? 'on' : '')} disabled={!health.wispr}
            title={health.wispr ? '' : 'WISPR_API_KEY not set'} onClick={() => switchEngine('wispr')}>
            ⚡ Wispr Flow {health.wispr ? '' : '(key not set)'}
          </button>
          <button className={'chip ' + (engine === 'browser' ? 'on' : '')} onClick={() => switchEngine('browser')}>🌐 Browser</button>
          <span className="muted small">AI: {health.llm}</span>
        </div>
      )}

      <section className="log">
        {log.map((m, i) => <div key={i} className={'bubble ' + m.who}>{m.text}</div>)}
        {interim && <div className="bubble me interim">{interim}</div>}
        <div ref={logEnd} />
      </section>

      {(issue || Object.keys(draft).length > 0) && !complaint && (
        <section className="card">
          <h3>{t.draft}</h3>
          {issue && <div className="row"><span>⚠️</span><b>{issue}</b></div>}
          {Object.entries(FIELD_LABEL).map(([k, labels]) => draft[k] && (
            <div className="row" key={k}><span>{labels[LI[lang]]}</span><b>{draft[k]}</b></div>
          ))}
        </section>
      )}

      {complaint && (
        <section className="card done">
          <h3>✅ {complaint.referenceNo}</h3>
          <p className="sim">{t.sim}</p>
          <h4>{t.letter}</h4>
          <pre className="letter">{complaint.letter}</pre>
          <button className="secondary" onClick={() => window.print()}>🖨️ {t.print}</button>
          <h4>{t.channels}</h4>
          <ul>{channels.map((c) => <li key={c.name}>{c.name}: {c.value.startsWith('http')
            ? <a href={c.value} target="_blank" rel="noreferrer">{c.value}</a> : <a href={'tel:' + c.value}>{c.value}</a>}</li>)}</ul>
        </section>
      )}

      <div className="mic-wrap">
        <button className={'mic ' + mode} onClick={startListening} disabled={!(canListen || canRecord) || mode === 'thinking'}
          aria-label={t.tap} style={mode === 'listening' ? { boxShadow: `0 0 0 ${6 + level * 30}px rgba(201,42,42,.35)` } : undefined}>
          {mode === 'listening' ? '⏹' : '🎤'}
        </button>
        <div className="status">{(canListen || canRecord) ? t[mode === 'idle' ? 'tap' : mode] : t.noMic}</div>
        {sttInfo && <div className="muted small">{sttInfo}</div>}
      </div>

      <form className="typed" onSubmit={submitTyped}>
        <input value={typed} onChange={(e) => setTyped(e.target.value)} placeholder={t.type} />
        <button type="submit">{t.send}</button>
      </form>

      <nav className="actions">
        <button className="secondary" onClick={restart}>↺ {t.restart}</button>
        <button className="secondary" onClick={track}>🔎 {t.track}</button>
        <label className="hf"><input type="checkbox" checked={handsFree} onChange={(e) => setHandsFree(e.target.checked)} /> 🔁</label>
      </nav>
    </main>
  );
}
