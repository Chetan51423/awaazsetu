package in.awaazsetu.dialog;

import in.awaazsetu.llm.LlmClient;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Rule-based understanding for Marathi / Hindi / English and code-mixed speech. Works with no API key. */
@Component
public class IntentEngine {
    private final LlmClient llm;

    public IntentEngine(LlmClient llm) { this.llm = llm; }

    public enum Command { RESTART, HELP, TRACK, NONE }
    public enum Decision { YES, CHANGE, CANCEL, NONE }

    static String norm(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (char c : s.toLowerCase(Locale.ROOT).toCharArray()) {
            // Devanagari digits -> ASCII
            b.append(c >= '०' && c <= '९' ? (char) ('0' + (c - '०')) : c);
        }
        return " " + b.toString().replaceAll("[.,!?।\\-/:]", " ").replaceAll("\\s+", " ").trim() + " ";
    }

    static boolean any(String t, String... words) {
        for (String w : words) if (t.contains(w)) return true;
        return false;
    }

    public Command command(String raw) {
        String t = norm(raw);
        if (any(t, "पुन्हा सुरू", "परत सुरू", "फिर से शुरू", "दोबारा शुरू", "restart", "start again", "start over")) return Command.RESTART;
        if (any(t, " मदत ", " मदद ", " help ")) return Command.HELP;
        if (any(t, "स्थिती", "स्थिति", "status", "track", "तक्रार कुठे", "शिकायत कहाँ", "शिकायत कहां", "कुठपर्यंत")) return Command.TRACK;
        return Command.NONE;
    }

    public Issue detectIssue(String raw) {
        Issue i = detectIssueRules(raw);
        if (i != null) return i;
        String l = llm.classify(raw, Arrays.stream(Issue.values()).map(Enum::name).toList());
        return l == null ? null : Issue.valueOf(l);
    }

    /** Rules only (no network) – used to rank multiple ASR alternatives cheaply. */
    public Issue detectIssueRules(String raw) {
        String t = norm(raw);
        Issue best = null; int bestScore = 0;
        // Order = priority on ties (most specific first)
        for (Issue i : List.of(Issue.BIOMETRIC_FAIL, Issue.CARD_INACTIVE, Issue.OVERCHARGING, Issue.LESS_QUANTITY, Issue.NOT_RECEIVED)) {
            int s = 0;
            for (String k : i.keywords) if (t.contains(k)) s++;
            if (s > bestScore) { bestScore = s; best = i; }
        }
        return best;
    }

    public Decision decision(String raw) {
        String t = norm(raw);
        if (any(t, "रद्द", "cancel", "radd", "नको", "नहीं चाहिए")) return Decision.CANCEL;
        if (any(t, "बदल", "change", "चूक", "गलत", "galat", "wrong", "नाही बरोबर", "सही नहीं")) return Decision.CHANGE;
        if (any(t, " हो ", " होय ", " हाँ ", " हां ", " हा ", " yes ", " ho ", " haan ", " han ", "बरोबर", "सही ", "correct", " ok ", "ठीक")) return Decision.YES;
        return Decision.NONE;
    }

    public Session.Field fieldFromSpeech(String raw) {
        String t = norm(raw);
        if (any(t, "नाव", "नाम", "name")) return Session.Field.NAME;
        if (any(t, "जिल्हा", "ज़िला", "जिला", "district")) return Session.Field.DISTRICT;
        if (any(t, "गाव", "गाँव", "गांव", "village", "town", "शहर")) return Session.Field.VILLAGE;
        if (any(t, "दुकान", "shop", "dealer")) return Session.Field.SHOP;
        if (any(t, "महिने", "महीने", "कालावधी", "अवधि", "duration", "month")) return Session.Field.DURATION;
        if (any(t, "कार्ड", "card", "नंबर", "number", "अंक")) return Session.Field.CARD;
        return null;
    }

    private static final Map<String, String> DIGIT_WORDS = new LinkedHashMap<>();
    static {
        String[][] w = {
            {"0", "शून्य", "zero", "shunya"}, {"1", "एक", "one", "ek"}, {"2", "दोन", "दो", "two", "don", "do"},
            {"3", "तीन", "three", "teen"}, {"4", "चार", "four", "char"}, {"5", "पाच", "पांच", "पाँच", "five", "panch", "pach"},
            {"6", "सहा", "छह", "छः", "six", "saha", "chhe"}, {"7", "सात", "seven", "saat"}, {"8", "आठ", "eight", "aath"},
            {"9", "नऊ", "नौ", "nine", "nau"}};
        for (String[] row : w) for (int i = 1; i < row.length; i++) DIGIT_WORDS.put(row[i], row[0]);
    }

    /** Converts "चार सात 1 two" -> "4712". */
    public String digits(String raw) {
        StringBuilder out = new StringBuilder();
        for (String tok : norm(raw).trim().split(" ")) {
            if (tok.matches("\\d+")) out.append(tok);
            else if (DIGIT_WORDS.containsKey(tok)) out.append(DIGIT_WORDS.get(tok));
        }
        return out.toString();
    }

    /** "दोन महिने" -> "2 months" style text in the user's language; falls back to raw speech. */
    public String duration(String raw, String lang) {
        String d = digits(raw);
        if (d.isEmpty() || d.length() > 2) return raw.trim();
        return d + switch (lang) { case "mr" -> " महिने"; case "hi" -> " महीने"; default -> " months"; };
    }

    private static final Pattern REF = Pattern.compile("(\\d{1,6})\\s*$");

    /** Extracts the numeric tail of a reference like "AWZ-2026-000012" or "बारा"->digits. */
    public Long refNumber(String raw) {
        String d = digits(raw);
        if (d.length() >= 8 && d.startsWith("20")) d = d.substring(4); // drop year in AWZ-2026-0001
        Matcher m = REF.matcher(d);
        return m.find() ? Long.parseLong(m.group(1)) : null;
    }

    public boolean mentionsMonths(String raw) {
        return any(norm(raw), "महिन", "महीन", "month");
    }

    public boolean isUnknown(String raw) {
        return any(norm(raw), "माहीत नाही", "माहित नाही", "पता नहीं", "don't know", "dont know", "not know", "मालूम नहीं");
    }
}
