package in.awaazsetu.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.*;

/**
 * Wispr Flow speech-to-text (REST API, https://api-docs.wisprflow.ai).
 * The API key stays on the server – the browser only sends 16 kHz WAV audio to /api/stt.
 * We pass the citizen's expected languages (code-mixing with English allowed), a dictionary of
 * PDS/government words that ASR usually gets wrong, and the question that was just asked as context.
 */
@Component
public class WisprClient {
    private static final Logger log = LoggerFactory.getLogger(WisprClient.class);

    /** Uncommon words for Wispr's dictionary_context – improves accuracy on civic vocabulary. */
    static final List<String> DICTIONARY = List.of(
        "रेशन", "शिधापत्रिका", "रेशन कार्ड", "स्वस्त धान्य दुकान", "तहसील", "तहसीलदार", "पुरवठा अधिकारी",
        "बायोमेट्रिक", "अंगठा", "आधार", "ई-पॉस", "राशन", "कोटेदार", "आपूर्ति", "जिल्हा", "ज़िला",
        "PDS", "NFSA", "ePoS", "Aadhaar", "AwaazSetu", "AWZ", "Sangli", "Kolhapur", "Satara", "Solapur", "Pune");

    private final String apiKey;
    private final String url;
    private final RestClient http;

    public WisprClient(@Value("${awaazsetu.wispr-api-key:}") String apiKey,
                       @Value("${awaazsetu.wispr-url:https://platform-api.wisprflow.ai/api/v1/dash/api}") String url) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.url = url;
        var rf = new SimpleClientHttpRequestFactory();
        rf.setConnectTimeout(5000);
        rf.setReadTimeout(20000);
        this.http = RestClient.builder().requestFactory(rf).build();
    }

    public boolean enabled() { return !apiKey.isEmpty(); }

    public record Result(String text, String detectedLanguage, Integer totalTimeMs) {}

    @SuppressWarnings("unchecked")
    public Result transcribe(String base64Wav, String lang, String lastQuestion, String field) {
        if (!enabled()) throw new IllegalStateException("WISPR_API_KEY not set");
        List<String> languages = "en".equals(lang) ? List.of("en", "hi") : List.of(lang, "en"); // allow code-mixing

        Map<String, Object> context = new LinkedHashMap<>();
        context.put("app", Map.of("name", "AwaazSetu", "type", "other"));
        List<String> dict = new ArrayList<>(DICTIONARY);
        if ("DISTRICT".equals(field) || "VILLAGE".equals(field)) dict.addAll(in.awaazsetu.dialog.District.vocabulary());
        context.put("dictionary_context", dict);
        if (lastQuestion != null && !lastQuestion.isBlank()) context.put("content_text", lastQuestion);

        Map<String, Object> body = Map.of("audio", base64Wav, "language", languages, "context", context);
        Map<String, Object> res = http.post().uri(url)
            .header("Authorization", "Bearer " + apiKey)
            .contentType(MediaType.APPLICATION_JSON)
            .body(body).retrieve().body(Map.class);
        if (res == null) throw new IllegalStateException("Empty response from Wispr Flow");
        log.info("Wispr Flow transcribed in {} ms ({})", res.get("total_time"), res.get("detected_language"));
        Object t = res.get("total_time");
        return new Result(String.valueOf(res.getOrDefault("text", "")).trim(),
            (String) res.get("detected_language"), t instanceof Number n ? n.intValue() : null);
    }
}
