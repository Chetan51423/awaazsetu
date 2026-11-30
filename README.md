# AwaazSetu 🎙️ – File a ration (PDS) grievance just by speaking

**Theme:** Public infrastructure & civic services · **Scaler × Wispr Flow Hackathon – Round 2**

Millions of rural, elderly and low-literacy citizens face missing ration, short quantity, fingerprint (biometric) failure or a cancelled ration card. Today, complaining about any of these means filling in forms, using websites or visiting an office. With AwaazSetu, the citizen **speaks in Marathi, Hindi or English (or a mix)**. The app understands the problem, asks one simple question at a time, reads everything back for confirmation, and produces a submission-ready complaint letter with the official channels to send it to.

## Run (one command, no keys needed)
```bash
docker compose up --build
```
Open **http://localhost:3000** in Chrome (desktop or Android). Allow microphone access.

No `.env` file is needed. To enable **Wispr Flow**, copy `.env.example` to `.env`, set `WISPR_API_KEY`, then run `docker compose up --build` again.

## Voice flow
1. Choose a language. The app greets you by voice.
2. The citizen speaks, e.g. *"मला दोन महिने रेशन मिळाले नाही"* ("I have not got ration for two months"). The app detects the issue (5 categories) and picks up the duration.
3. One question at a time: name → district → village → shop → duration → last 4 digits of the card (spoken digits like "चार सात एक दोन" ("four seven one two") work).
4. Review: the full complaint is read aloud. Reply **हो / बदला / रद्द करा** ("yes / change / cancel"). You can change a single field ("नाव बदला", "change the name").
5. The complaint letter is generated in the citizen's language, with a **clearly labelled SIMULATED reference** and the official helplines and portals.
6. Track by voice: *"तक्रार स्थिती"* ("complaint status"), then say the reference number.

## Error recovery
| Situation | Behaviour |
|---|---|
| Silence / low recognition confidence | Asks the citizen to move closer and repeat, then asks the same question again |
| Unclear problem | Gives example sentences instead of guessing |
| Card number not heard as 4 digits | Asks for the digits one by one |
| Internet lost | Progress is saved in localStorage and the turn is resent automatically when back online |
| API down | Tells the user the service is temporarily unavailable and retries |
| Confused user | "मदत" / "help", "पुन्हा सुरू" / "restart" at any time |
| Submission | **Never** claims a government submission. References are marked SIMULATED |

## Architecture
```
React + Vite (nginx :3000) ──/api──► Spring Boot 3 / Java 21 (:8080) ──► PostgreSQL 16
   Browser STT/TTS (mr-IN, hi-IN, en-IN)     Rule-based multilingual NLU + dialog state machine
   Wispr Flow dictation in text box          Optional Gemini fallback (category-only, never invents facts)
```

## ⚡ Wispr Flow integration (primary speech engine)
| Where | How |
|---|---|
| `frontend/src/recorder.js` | Captures mic audio, detects when the speaker stops (voice-activity detection with a learned noise floor), resamples to **16 kHz mono PCM WAV**, base64-encodes it |
| `POST /api/stt` → `WisprClient.java` | Server calls the **Wispr Flow REST API** (`platform-api.wisprflow.ai/api/v1/dash/api`) with `Authorization: Bearer $WISPR_API_KEY`. The key never reaches the browser |
| Language hint | `language: ["mr","en"]` / `["hi","en"]`, so Marathi-English and Hindi-English code-mixing is transcribed correctly |
| Context | `dictionary_context` holds PDS words (रेशन, शिधापत्रिका, तहसील, ePoS, Aadhaar, district names), and `content_text` holds the question just asked, which improves accuracy on short answers |
| Fallback | No key or an API error: the UI switches automatically to browser speech recognition. The text box also accepts dictation from the **Wispr Flow desktop/mobile app** |

The UI shows which engine is active (⚡ Wispr Flow / 🌐 Browser), plus the detected language and response time.

## Voice stack and fallbacks
- **Speech-to-text:** Wispr Flow API when `WISPR_API_KEY` is set. Otherwise the browser Web Speech API (free, no key). The dialog API accepts plain text, so other engines (Sarvam, Bhashini) can be plugged in.
- **Text-to-speech:** browser speechSynthesis, using a slower speaking rate. For Marathi, a Hindi voice is used if no Marathi voice is installed.
- **Understanding:** keyword and intent engine for Marathi, Hindi, English and romanised text. Works fully offline from any AI provider. Gemini is used only when a key is set, and only to choose a category.

## API
`POST /api/session {lang}` · `POST /api/turn {sessionId, lang, text, confidence}` · `POST /api/stt {audio, lang, question}` (Wispr Flow) · `GET /api/complaints/{ref}` · `GET /api/channels` · `GET /api/health`

## Local dev without Docker
```bash
cd backend && DB_URL=jdbc:h2:mem:awaaz DB_USER=sa DB_PASSWORD= mvn spring-boot:run
cd frontend && npm install && npm run dev   # http://localhost:3000
```
