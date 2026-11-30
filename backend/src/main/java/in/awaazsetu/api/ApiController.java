package in.awaazsetu.api;

import in.awaazsetu.dialog.DialogService;
import in.awaazsetu.dialog.DialogService.Reply;
import in.awaazsetu.dialog.DialogService.Turn;
import in.awaazsetu.llm.LlmClient;
import in.awaazsetu.llm.WisprClient;
import org.springframework.http.HttpStatus;
import in.awaazsetu.model.Complaint;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {
    private final DialogService dialog;
    private final LlmClient llm;
    private final WisprClient wispr;

    public ApiController(DialogService dialog, LlmClient llm, WisprClient wispr) {
        this.dialog = dialog; this.llm = llm; this.wispr = wispr;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP",
            "wispr", wispr.enabled(),
            "speech", wispr.enabled() ? "Wispr Flow API (server-side key)" : "Wispr Flow key not set – using browser speech",
            "llm", llm.enabled() ? "Gemini enabled" : "LLM key not set – using built-in rule engine");
    }

    public record SttRequest(String audio, String lang, String question, String sessionId) {}

    /** Speech-to-text through Wispr Flow. Browser sends base64 16 kHz mono WAV. */
    @PostMapping("/stt")
    public ResponseEntity<Map<String, Object>> stt(@RequestBody SttRequest req) {
        if (!wispr.enabled())
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "WISPR_API_KEY not set"));
        if (req.audio() == null || req.audio().isBlank())
            return ResponseEntity.badRequest().body(Map.of("error", "no audio"));
        try {
            var r = wispr.transcribe(req.audio(), req.lang() == null ? "mr" : req.lang(), req.question(), dialog.currentField(req.sessionId()));
            Map<String, Object> out = new java.util.HashMap<>();
            out.put("text", r.text());
            out.put("engine", "wispr-flow");
            out.put("detectedLanguage", r.detectedLanguage());
            out.put("ms", r.totalTimeMs());
            return ResponseEntity.ok(out);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("error", "Wispr Flow unavailable: " + e.getMessage()));
        }
    }

    @PostMapping("/session")
    public Reply start(@RequestBody(required = false) Map<String, String> body) {
        return dialog.start(body == null ? "mr" : body.getOrDefault("lang", "mr"));
    }

    @PostMapping("/turn")
    public Reply turn(@RequestBody Turn turn) { return dialog.handle(turn); }

    @GetMapping("/complaints/{ref}")
    public ResponseEntity<Complaint> get(@PathVariable String ref) {
        return dialog.find(ref).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    /** Verified official channels shown to the citizen (no invented integrations). */
    @GetMapping("/channels")
    public List<Map<String, String>> channels() {
        return List.of(
            Map.of("name", "NFSA / State PDS helpline", "value", "1967"),
            Map.of("name", "Maharashtra PDS toll-free", "value", "1800-22-4950"),
            Map.of("name", "Maharashtra Food & Civil Supplies", "value", "https://mahafood.gov.in"),
            Map.of("name", "CPGRAMS (national grievance portal)", "value", "https://pgportal.gov.in"));
    }
}
