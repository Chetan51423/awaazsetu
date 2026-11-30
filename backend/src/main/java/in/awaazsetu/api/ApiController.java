package in.awaazsetu.api;

import in.awaazsetu.dialog.DialogService;
import in.awaazsetu.dialog.DialogService.Reply;
import in.awaazsetu.dialog.DialogService.Turn;
import in.awaazsetu.llm.LlmClient;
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

    public ApiController(DialogService dialog, LlmClient llm) { this.dialog = dialog; this.llm = llm; }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP",
            "llm", llm.enabled() ? "Gemini enabled" : "LLM key not set – using built-in rule engine",
            "speech", "Browser speech (no key). Wispr Flow dictation works in the text box.");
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
