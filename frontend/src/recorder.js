// Records microphone audio as 16 kHz mono PCM WAV (the format Wispr Flow's API expects)
// with simple voice-activity detection: stops after the speaker goes quiet.
export const canRecord = typeof navigator !== 'undefined' && !!navigator.mediaDevices?.getUserMedia;

const TARGET_RATE = 16000;
let stopFlag = false;
export function stopRecording() { stopFlag = true; }

/**
 * @param onLevel (0..1) called continuously for a level meter
 * @returns Promise<{ base64: string, seconds: number, heardSpeech: boolean }>
 */
export async function recordUtterance({ onLevel, silenceMs = 1500, maxMs = 15000, noSpeechMs = 7000 } = {}) {
  stopFlag = false;
  const stream = await navigator.mediaDevices.getUserMedia({
    audio: { channelCount: 1, echoCancellation: true, noiseSuppression: true, autoGainControl: true },
  });
  const ctx = new (window.AudioContext || window.webkitAudioContext)();
  const src = ctx.createMediaStreamSource(stream);
  const proc = ctx.createScriptProcessor(4096, 1, 1);
  const chunks = [];
  const started = performance.now();
  let lastVoice = 0, heardSpeech = false, noiseFloor = 0.01;

  return new Promise((resolve, reject) => {
    proc.onaudioprocess = (e) => {
      const data = e.inputBuffer.getChannelData(0);
      chunks.push(new Float32Array(data));
      let sum = 0;
      for (let i = 0; i < data.length; i++) sum += data[i] * data[i];
      const rms = Math.sqrt(sum / data.length);
      onLevel?.(Math.min(1, rms * 12));
      const now = performance.now() - started;
      if (now < 400) noiseFloor = Math.max(noiseFloor, rms); // learn background noise first
      if (rms > Math.max(0.02, noiseFloor * 2.2)) { heardSpeech = true; lastVoice = now; }
      const done = stopFlag
        || now > maxMs
        || (heardSpeech && now - lastVoice > silenceMs)
        || (!heardSpeech && now > noSpeechMs);
      if (done) finish();
    };
    src.connect(proc);
    proc.connect(ctx.destination);

    function finish() {
      proc.onaudioprocess = null;
      proc.disconnect(); src.disconnect();
      stream.getTracks().forEach((t) => t.stop());
      const rate = ctx.sampleRate;
      ctx.close();
      try {
        const pcm = downsample(merge(chunks), rate, TARGET_RATE);
        resolve({ base64: toBase64(encodeWav(pcm, TARGET_RATE)), seconds: pcm.length / TARGET_RATE, heardSpeech });
      } catch (err) { reject(err); }
    }
  });
}

function merge(chunks) {
  const out = new Float32Array(chunks.reduce((n, c) => n + c.length, 0));
  let o = 0;
  for (const c of chunks) { out.set(c, o); o += c.length; }
  return out;
}

function downsample(buf, from, to) {
  if (from === to) return buf;
  const ratio = from / to, len = Math.floor(buf.length / ratio), out = new Float32Array(len);
  for (let i = 0; i < len; i++) {
    // average the samples in each window (cheap low-pass filter)
    const s = Math.floor(i * ratio), e = Math.min(buf.length, Math.floor((i + 1) * ratio));
    let sum = 0;
    for (let j = s; j < e; j++) sum += buf[j];
    out[i] = sum / Math.max(1, e - s);
  }
  return out;
}

function encodeWav(samples, rate) {
  const buf = new ArrayBuffer(44 + samples.length * 2), v = new DataView(buf);
  const str = (o, s) => { for (let i = 0; i < s.length; i++) v.setUint8(o + i, s.charCodeAt(i)); };
  str(0, 'RIFF'); v.setUint32(4, 36 + samples.length * 2, true); str(8, 'WAVE');
  str(12, 'fmt '); v.setUint32(16, 16, true); v.setUint16(20, 1, true); v.setUint16(22, 1, true);
  v.setUint32(24, rate, true); v.setUint32(28, rate * 2, true); v.setUint16(32, 2, true); v.setUint16(34, 16, true);
  str(36, 'data'); v.setUint32(40, samples.length * 2, true);
  for (let i = 0; i < samples.length; i++) {
    const s = Math.max(-1, Math.min(1, samples[i]));
    v.setInt16(44 + i * 2, s < 0 ? s * 0x8000 : s * 0x7fff, true);
  }
  return buf;
}

function toBase64(arrayBuffer) {
  const bytes = new Uint8Array(arrayBuffer);
  let bin = '';
  for (let i = 0; i < bytes.length; i += 0x8000) bin += String.fromCharCode.apply(null, bytes.subarray(i, i + 0x8000));
  return btoa(bin);
}
