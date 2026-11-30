package in.awaazsetu.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Optional Gemini fallback for intent detection. If GEMINI_API_KEY is not set the app
 * keeps working with the rule engine and the UI shows "LLM key not set".
 * The LLM is only allowed to pick a category from a fixed list - it never invents rules or statuses.
 */
@Component
public class LlmClient {
    private static final Logger log = LoggerFactory.getLogger(LlmClient.class);
    private final String apiKey;
    private final String model;
    private final RestClient http;

    public LlmClient(@Value("${awaazsetu.gemini-api-key:}") String apiKey,
                     @Value("${awaazsetu.gemini-model:gemini-2.0-flash}") String model) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        var rf = new SimpleClientHttpRequestFactory();
        rf.setConnectTimeout(4000);
        rf.setReadTimeout(8000);
        this.http = RestClient.builder().requestFactory(rf)
            .baseUrl("https://generativelanguage.googleapis.com").build();
    }

    public boolean enabled() { return !apiKey.isEmpty(); }

    /** Returns one of the given labels, or null when disabled / unsure / failing. */
    @SuppressWarnings("unchecked")
    public String classify(String text, List<String> labels) {
        if (!enabled() || text == null || text.isBlank()) return null;
        String prompt = "A citizen in India described a ration (PDS) problem, possibly in Marathi, Hindi, "
            + "English or a mix. Reply with exactly one label from " + labels
            + " or NONE if it does not fit. Text: \"" + text.replace("\"", "'") + "\"";
        try {
            Map<String, Object> body = Map.of("contents",
                List.of(Map.of("parts", List.of(Map.of("text", prompt)))));
            Map<String, Object> res = http.post()
                .uri("/v1beta/models/{m}:generateContent", model)
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(Map.class);
            var cand = (List<Map<String, Object>>) res.get("candidates");
            var parts = (List<Map<String, Object>>) ((Map<String, Object>) cand.get(0).get("content")).get("parts");
            String out = String.valueOf(parts.get(0).get("text")).trim().toUpperCase();
            return labels.stream().filter(out::contains).findFirst().orElse(null);
        } catch (Exception e) {
            log.warn("LLM unavailable, falling back to rules: {}", e.getMessage());
            return null;
        }
    }
}
