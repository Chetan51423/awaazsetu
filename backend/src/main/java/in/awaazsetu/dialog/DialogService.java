package in.awaazsetu.dialog;

import in.awaazsetu.dialog.Session.Field;
import in.awaazsetu.dialog.Session.Stage;
import in.awaazsetu.model.Complaint;
import in.awaazsetu.model.ComplaintRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Voice dialog state machine: understand -> clarify one question at a time -> review -> confirm -> save. */
@Service
public class DialogService {
    private final IntentEngine nlu;
    private final ComplaintRepository repo;
    private final double minConfidence;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public DialogService(IntentEngine nlu, ComplaintRepository repo,
                         @Value("${awaazsetu.min-confidence:0.45}") double minConfidence) {
        this.nlu = nlu; this.repo = repo; this.minConfidence = minConfidence;
    }

    /** alternatives = extra ASR hypotheses (browser n-best list); we pick the one that makes sense for the current question. */
    public record Turn(String sessionId, String lang, String text, Double confidence, List<String> alternatives) {}

    private record Pick(String text, boolean understood) {}

    /** Accuracy boost: choose the first hypothesis that parses for the question being asked. */
    private Pick pick(Session s, List<String> cands) {
        for (String c : cands) if (nlu.command(c) != IntentEngine.Command.NONE) return new Pick(c, true);
        for (String c : cands) {
            boolean ok = switch (s.stage) {
                case ISSUE, DONE -> nlu.detectIssueRules(c) != null;
                case REVIEW -> nlu.decision(c) != IntentEngine.Decision.NONE;
                case CHOOSE_FIELD -> nlu.fieldFromSpeech(c) != null;
                case TRACK -> nlu.refNumber(c) != null;
                case FIELD -> switch (s.current) {
                    case CARD -> nlu.digits(c).length() >= 4;
                    case DISTRICT -> District.match(c, s.lang) != null;
                    case DURATION -> !nlu.digits(c).isEmpty();
                    default -> false;
                };
            };
            if (ok) return new Pick(c, true);
        }
        return new Pick(cands.isEmpty() ? "" : cands.get(0), false);
    }

    /** Current question's field – the frontend forwards it to Wispr Flow as context. */
    public String currentField(String sessionId) {
        Session s = sessionId == null ? null : sessions.get(sessionId);
        return s == null || s.stage != Stage.FIELD || s.current == null ? null : s.current.name();
    }

    public record Reply(String sessionId, String stage, String say, String field,
                        Map<String, String> draft, String issue, Complaint complaint, boolean listen) {}

    public Reply start(String lang) {
        sessions.entrySet().removeIf(e -> e.getValue().lastSeen.isBefore(Instant.now().minusSeconds(3600)));
        Session s = new Session(UUID.randomUUID().toString());
        s.lang = safeLang(lang);
        sessions.put(s.id, s);
        return reply(s, Msg.get("greet", s.lang), null);
    }

    @Transactional
    public Reply handle(Turn t) {
        Session s = sessions.computeIfAbsent(Optional.ofNullable(t.sessionId()).orElse(UUID.randomUUID().toString()), Session::new);
        s.lastSeen = Instant.now();
        if (t.lang() != null) s.lang = safeLang(t.lang());
        String L = s.lang;
        List<String> cands = new ArrayList<>();
        if (t.text() != null && !t.text().isBlank()) cands.add(t.text().trim());
        if (t.alternatives() != null)
            t.alternatives().stream().filter(a -> a != null && !a.isBlank()).map(String::trim)
                .filter(a -> !cands.contains(a)).forEach(cands::add);
        Pick p = pick(s, cands);
        String text = p.text();

        // Recovery: silence, or low confidence on something we could not validate -> ask to repeat, never guess.
        boolean lowConf = t.confidence() != null && t.confidence() > 0 && t.confidence() < minConfidence;
        if (text.isEmpty() || (lowConf && !p.understood())) {
            return reply(s, Msg.get("low_conf", L) + " " + currentQuestion(s), null);
        }

        switch (nlu.command(text)) {
            case RESTART -> { s.reset(); return reply(s, Msg.get("restart", L), null); }
            case HELP -> { return reply(s, Msg.get("help", L) + " " + currentQuestion(s), null); }
            case TRACK -> { if (s.stage != Stage.FIELD) { s.stage = Stage.TRACK; return reply(s, Msg.get("ask_ref", L), null); } }
            default -> {}
        }

        return switch (s.stage) {
            case ISSUE, DONE -> onIssue(s, text);
            case FIELD -> onField(s, text);
            case REVIEW -> onReview(s, text);
            case CHOOSE_FIELD -> onChooseField(s, text);
            case TRACK -> onTrack(s, text);
        };
    }

    private Reply onIssue(Session s, String text) {
        if (s.stage == Stage.DONE) s.reset();
        Issue i = nlu.detectIssue(text);
        if (i == null) return reply(s, Msg.get("issue_unclear", s.lang), null);
        s.issue = i; s.statement = text;
        // If the first sentence already said the duration ("for two months"), capture it.
        if (nlu.mentionsMonths(text)) {
            String d = nlu.duration(text, s.lang);
            if (!d.equals(text.trim())) s.data.put(Field.DURATION, d);
        }
        return askNext(s, Msg.get("issue_ok", s.lang, i.label(s.lang)) + " ");
    }

    private Reply onField(Session s, String text) {
        Field f = s.current;
        String value;
        if (f == Field.CARD) {
            String d = nlu.digits(text);
            if (d.length() < 4) return reply(s, Msg.get("card_invalid", s.lang), null);
            value = d.substring(d.length() - 4);
        } else if (f == Field.DISTRICT) {
            String d = District.match(text, s.lang);
            value = d != null ? d : text; // outside Maharashtra: keep what was said
        } else if (f == Field.DURATION) {
            value = nlu.duration(text, s.lang);
        } else if (f == Field.SHOP && nlu.isUnknown(text)) {
            value = Msg.get("unknown", s.lang);
        } else {
            value = text;
        }
        s.data.put(f, value);
        if (s.editingSingle) { s.editingSingle = false; return review(s); }
        return askNext(s, "");
    }

    private Reply askNext(Session s, String prefix) {
        Field next = s.nextMissing();
        if (next == null) return review(s);
        s.stage = Stage.FIELD; s.current = next;
        return reply(s, prefix + question(next, s.lang), next);
    }

    private Reply review(Session s) {
        s.stage = Stage.REVIEW; s.current = null;
        String card = String.join(" ", s.data.get(Field.CARD).split("")); // read digits one by one
        return reply(s, Msg.get("review", s.lang, s.issue.label(s.lang), s.data.get(Field.NAME), s.data.get(Field.DISTRICT),
            s.data.get(Field.VILLAGE), s.data.get(Field.SHOP), s.data.get(Field.DURATION), card), null);
    }

    private Reply onReview(Session s, String text) {
        return switch (nlu.decision(text)) {
            case YES -> save(s);
            case CHANGE -> {
                Field f = nlu.fieldFromSpeech(text);
                if (f != null) yield editField(s, f);
                s.stage = Stage.CHOOSE_FIELD;
                yield reply(s, Msg.get("which_field", s.lang), null);
            }
            case CANCEL -> { s.reset(); s.stage = Stage.DONE; yield reply(s, Msg.get("cancelled", s.lang), null); }
            case NONE -> reply(s, Msg.get("review_unclear", s.lang), null);
        };
    }

    private Reply onChooseField(Session s, String text) {
        Field f = nlu.fieldFromSpeech(text);
        return f == null ? reply(s, Msg.get("which_field", s.lang), null) : editField(s, f);
    }

    private Reply editField(Session s, Field f) {
        s.stage = Stage.FIELD; s.current = f; s.editingSingle = true;
        return reply(s, question(f, s.lang), f);
    }

    private Reply save(Session s) {
        Complaint c = new Complaint();
        c.setReferenceNo("TMP-" + UUID.randomUUID());
        c.setLanguage(s.lang);
        c.setIssueType(s.issue.name());
        c.setCitizenName(s.data.get(Field.NAME));
        c.setDistrict(s.data.get(Field.DISTRICT));
        c.setVillage(s.data.get(Field.VILLAGE));
        c.setShop(s.data.get(Field.SHOP));
        c.setDuration(s.data.get(Field.DURATION));
        c.setCardLast4(s.data.get(Field.CARD));
        c.setOriginalStatement(s.statement);
        c.setStatus("Prepared – not yet submitted to government (SIMULATED)");
        c = repo.save(c);
        c.setReferenceNo(String.format("AWZ-%d-%04d", Year.now().getValue(), c.getId()));
        c.setLetter(LetterBuilder.build(c, s.issue, s.lang));
        c = repo.save(c);
        s.stage = Stage.DONE;
        String spokenRef = String.join(" ", c.getReferenceNo().replace("-", " ").split(""));
        Reply r = reply(s, Msg.get("saved", s.lang, spokenRef.replaceAll("\\s+", " ")), null);
        return new Reply(r.sessionId(), r.stage(), r.say(), null, r.draft(), r.issue(), c, false);
    }

    private Reply onTrack(Session s, String text) {
        Long n = nlu.refNumber(text);
        Optional<Complaint> c = n == null ? Optional.empty() : repo.findById(n);
        if (c.isEmpty()) return reply(s, Msg.get("ref_not_found", s.lang), null);
        s.stage = Stage.DONE;
        Complaint x = c.get();
        String date = DateTimeFormatter.ofPattern("dd-MM-yyyy").withZone(ZoneId.of("Asia/Kolkata")).format(x.getCreatedAt());
        Reply r = reply(s, Msg.get("status", s.lang, x.getReferenceNo(), x.getStatus(), date), null);
        return new Reply(r.sessionId(), r.stage(), r.say(), null, r.draft(), r.issue(), x, false);
    }

    public Optional<Complaint> find(String ref) { return repo.findByReferenceNoIgnoreCase(ref); }

    private String currentQuestion(Session s) {
        return switch (s.stage) {
            case FIELD -> question(s.current, s.lang);
            case REVIEW -> Msg.get("review_unclear", s.lang);
            case CHOOSE_FIELD -> Msg.get("which_field", s.lang);
            case TRACK -> Msg.get("ask_ref", s.lang);
            default -> "";
        };
    }

    private static String question(Field f, String lang) {
        return Msg.get(switch (f) {
            case NAME -> "ask_name"; case DISTRICT -> "ask_district"; case VILLAGE -> "ask_village";
            case SHOP -> "ask_shop"; case DURATION -> "ask_duration"; case CARD -> "ask_card";
        }, lang);
    }

    private Reply reply(Session s, String say, Field f) {
        Map<String, String> draft = new LinkedHashMap<>();
        s.data.forEach((k, v) -> draft.put(k.name(), v));
        return new Reply(s.id, s.stage.name(), say.trim(), f == null ? null : f.name(), draft,
            s.issue == null ? null : s.issue.label(s.lang), null, s.stage != Stage.DONE);
    }

    private static String safeLang(String l) { return List.of("mr", "hi", "en").contains(l) ? l : "mr"; }
}
