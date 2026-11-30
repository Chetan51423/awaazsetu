package in.awaazsetu.dialog;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

/** In-memory conversation state for one citizen. Nothing is saved to the database until confirmation. */
public class Session {
    public enum Stage { ISSUE, FIELD, REVIEW, CHOOSE_FIELD, TRACK, DONE }
    public enum Field { NAME, DISTRICT, VILLAGE, SHOP, DURATION, CARD }

    public final String id;
    public String lang = "mr";
    public Stage stage = Stage.ISSUE;
    public Issue issue;
    public String statement;
    public Field current;
    public boolean editingSingle;
    public final Map<Field, String> data = new EnumMap<>(Field.class);
    public Instant lastSeen = Instant.now();

    public Session(String id) { this.id = id; }

    public Field nextMissing() {
        for (Field f : Field.values()) if (!data.containsKey(f)) return f;
        return null;
    }

    public void reset() {
        stage = Stage.ISSUE; issue = null; statement = null; current = null; editingSingle = false; data.clear();
    }
}
