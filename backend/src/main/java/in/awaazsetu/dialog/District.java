package in.awaazsetu.dialog;

import java.util.*;

/**
 * Maharashtra's 36 districts with Marathi, Hindi-spelling and old-name aliases.
 * Fuzzy matching (edit distance) repairs common ASR mistakes like "कोल्हापुर", "sangali", "nagar".
 */
public final class District {
    private District() {}

    private record D(String en, String mr, List<String> aliases) {}

    private static final List<D> ALL = List.of(
        d("Mumbai City", "मुंबई शहर", "mumbai", "मुंबई", "bombay"), d("Mumbai Suburban", "मुंबई उपनगर", "mumbai suburban", "उपनगर"),
        d("Thane", "ठाणे", "thane", "ठाणा", "thana"), d("Palghar", "पालघर", "palghar"), d("Raigad", "रायगड", "raigad", "रायगढ़", "alibag"),
        d("Ratnagiri", "रत्नागिरी", "ratnagiri"), d("Sindhudurg", "सिंधुदुर्ग", "sindhudurg"), d("Pune", "पुणे", "pune", "poona", "पूना"),
        d("Satara", "सातारा", "satara", "सतारा"), d("Sangli", "सांगली", "sangli", "sangali", "सांगलि"),
        d("Kolhapur", "कोल्हापूर", "kolhapur", "कोल्हापुर"), d("Solapur", "सोलापूर", "solapur", "sholapur", "सोलापुर"),
        d("Ahilyanagar", "अहिल्यानगर", "ahilyanagar", "ahmednagar", "अहमदनगर", "nagar"), d("Nashik", "नाशिक", "nashik", "nasik", "नासिक"),
        d("Dhule", "धुळे", "dhule", "धुले", "dhulia"), d("Nandurbar", "नंदुरबार", "nandurbar"), d("Jalgaon", "जळगाव", "jalgaon", "जलगांव", "जलगाँव"),
        d("Chhatrapati Sambhajinagar", "छत्रपती संभाजीनगर", "sambhajinagar", "aurangabad", "औरंगाबाद", "संभाजीनगर"),
        d("Jalna", "जालना", "jalna"), d("Beed", "बीड", "beed", "bid"), d("Latur", "लातूर", "latur", "लातुर"),
        d("Dharashiv", "धाराशिव", "dharashiv", "osmanabad", "उस्मानाबाद"), d("Nanded", "नांदेड", "nanded", "नांदेड़"),
        d("Parbhani", "परभणी", "parbhani", "परभनी"), d("Hingoli", "हिंगोली", "hingoli"), d("Buldhana", "बुलढाणा", "buldhana", "बुलढाना"),
        d("Akola", "अकोला", "akola"), d("Washim", "वाशिम", "washim"), d("Amravati", "अमरावती", "amravati", "amraoti"),
        d("Yavatmal", "यवतमाळ", "yavatmal", "यवतमाल"), d("Wardha", "वर्धा", "wardha"), d("Nagpur", "नागपूर", "nagpur", "नागपुर"),
        d("Bhandara", "भंडारा", "bhandara"), d("Gondia", "गोंदिया", "gondia", "gondiya"), d("Chandrapur", "चंद्रपूर", "chandrapur", "चंद्रपुर"),
        d("Gadchiroli", "गडचिरोली", "gadchiroli"));

    private static D d(String en, String mr, String... aliases) { return new D(en, mr, List.of(aliases)); }

    /** All names – also sent to Wispr Flow as dictionary context when we ask for the district. */
    public static List<String> vocabulary() {
        List<String> v = new ArrayList<>();
        for (D d : ALL) { v.add(d.en); v.add(d.mr); }
        return v;
    }

    private static final Set<String> FILLER = Set.of("जिल्हा", "जिल्ह्यात", "ज़िला", "जिला", "district", "माझा", "मेरा", "आहे", "है",
        "my", "is", "in", "the", "मी", "मैं", "राहतो", "रहता", "से", "हूँ", "हूं");

    /** Returns the canonical district name in the user's language, or null if nothing is close enough. */
    public static String match(String raw, String lang) {
        String t = IntentEngine.norm(raw).trim();
        List<String> tokens = new ArrayList<>();
        for (String w : t.split(" ")) if (!FILLER.contains(w) && !w.isBlank()) tokens.add(w);
        List<String> grams = new ArrayList<>(tokens);
        for (int i = 0; i + 1 < tokens.size(); i++) grams.add(tokens.get(i) + " " + tokens.get(i + 1));

        D best = null; double bestScore = 0;
        for (D d : ALL) {
            List<String> names = new ArrayList<>(d.aliases);
            names.add(d.en.toLowerCase(Locale.ROOT)); names.add(d.mr);
            for (String n : names) {
                if ((" " + t + " ").contains(" " + n + " ")) return label(d, lang); // exact
                for (String g : grams) {
                    if (g.length() < 3) continue;
                    double s = similarity(g, n);
                    if (s > bestScore) { bestScore = s; best = d; }
                }
            }
        }
        return bestScore >= 0.72 ? label(best, lang) : null;
    }

    private static String label(D d, String lang) { return "en".equals(lang) ? d.en : d.mr; }

    static double similarity(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) dp[i][0] = i;
        for (int j = 0; j <= b.length(); j++) dp[0][j] = j;
        for (int i = 1; i <= a.length(); i++)
            for (int j = 1; j <= b.length(); j++)
                dp[i][j] = Math.min(Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
        return 1.0 - (double) dp[a.length()][b.length()] / Math.max(a.length(), b.length());
    }
}
