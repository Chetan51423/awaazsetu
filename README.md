# AwaazSetu 🎙️ – File a ration (PDS) grievance just by speaking

**Theme:** Public infrastructure & civic services · **Scaler × Wispr Flow Hackathon – Round 2**

Millions of rural, elderly and low-literacy citizens face missing ration, short quantity, fingerprint (biometric) failure or a cancelled ration card. Today, complaining about any of these means filling in forms, using websites or visiting an office. With AwaazSetu, the citizen **speaks in Marathi, Hindi or English (or a mix)**. The app understands the problem, asks one simple question at a time, reads everything back for confirmation, and produces a submission-ready complaint letter with the official channels to send it to.

## Run (one command, no keys needed)
```bash
docker compose up --build
```
Open **http://localhost:3000** in Chrome (desktop or Android). Allow microphone access.

No `.env` file is needed. Copy `.env.example` to `.env` only if you want to add the optional `GEMINI_API_KEY`.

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

## Voice stack and fallbacks
- **Speech-to-text:** browser Web Speech API (free, no key). **Wispr Flow:** citizens or a helper at a CSC centre can dictate into the text box with Wispr Flow in any language. The backend accepts plain text, so any speech-to-text engine (e.g. Sarvam or Bhashini) can be plugged in.
- **Text-to-speech:** browser speechSynthesis, using a slower speaking rate. For Marathi, a Hindi voice is used if no Marathi voice is installed.
- **Understanding:** keyword and intent engine for Marathi, Hindi, English and romanised text. Works fully offline from any AI provider. Gemini is used only when a key is set, and only to choose a category.

## API
`POST /api/session {lang}` · `POST /api/turn {sessionId, lang, text, confidence}` · `GET /api/complaints/{ref}` · `GET /api/channels` · `GET /api/health`

## Local dev without Docker
```bash
cd backend && DB_URL=jdbc:h2:mem:awaaz DB_USER=sa DB_PASSWORD= mvn spring-boot:run
cd frontend && npm install && npm run dev   # http://localhost:3000
```
