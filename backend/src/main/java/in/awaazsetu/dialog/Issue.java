package in.awaazsetu.dialog;

import java.util.List;

/** PDS grievance categories with multilingual + code-mixed keywords (Devanagari and romanised). */
public enum Issue {
    NOT_RECEIVED("रेशन मिळाले नाही", "राशन नहीं मिला", "Ration not received",
        List.of("मिळाले नाही", "मिळालं नाही", "मिळत नाही", "दिले नाही", "दिलं नाही", "नहीं मिला", "नही मिला", "नहीं मिल",
                "नहीं दिया", "not received", "not given", "didn't get", "did not get", "not get", "milala nahi", "nahi mila", "nahi diya", "no ration")),
    LESS_QUANTITY("कमी धान्य मिळाले", "कम राशन मिला", "Less quantity given",
        List.of("कमी", "कम ", "कम दिया", "कम मिला", "कमी दिले", "less", "short", "kami", "kam diya", "underweight", "वजन", "weight")),
    BIOMETRIC_FAIL("अंगठा / बायोमेट्रिक अडचण", "अंगूठा / बायोमेट्रिक समस्या", "Biometric / fingerprint failure",
        List.of("अंगठा", "अंगूठा", "अंगुठा", "बायोमेट्रिक", "ठसा", "fingerprint", "biometric", "thumb", "machine", "मशीन", "pos", "angtha", "angootha")),
    CARD_INACTIVE("रेशन कार्ड बंद / रद्द", "राशन कार्ड बंद / रद्द", "Ration card inactive / cancelled",
        List.of("कार्ड बंद", "कार्ड रद्द", "नाव कमी", "नाम कट", "नाम हटा", "card band", "card is band", "card band hai", "कार्ड बंद झाले", "inactive", "card inactive", "card cancel", "card blocked", "name removed", "deleted")),
    OVERCHARGING("जास्त पैसे घेतले", "ज़्यादा पैसे लिए", "Overcharging by dealer",
        List.of("जास्त पैसे", "ज्यादा पैसे", "ज़्यादा पैसे", "पैसे मागितले", "पैसे माँगे", "extra money", "overcharg", "more money", "jasta paise", "jyada paise"));

    public final String mr, hi, en;
    public final List<String> keywords;

    Issue(String mr, String hi, String en, List<String> keywords) {
        this.mr = mr; this.hi = hi; this.en = en; this.keywords = keywords;
    }

    public String label(String lang) {
        return switch (lang) { case "mr" -> mr; case "hi" -> hi; default -> en; };
    }
}
