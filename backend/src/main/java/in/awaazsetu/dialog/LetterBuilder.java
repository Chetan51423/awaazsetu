package in.awaazsetu.dialog;

import in.awaazsetu.model.Complaint;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Builds a submission-ready grievance letter in the citizen's language. */
public final class LetterBuilder {
    private LetterBuilder() {}

    public static String build(Complaint c, Issue issue, String lang) {
        String date = DateTimeFormatter.ofPattern("dd-MM-yyyy").withZone(ZoneId.of("Asia/Kolkata")).format(c.getCreatedAt());
        String card = "XXXX-XXXX-" + c.getCardLast4();
        return switch (lang) {
            case "mr" -> """
                प्रति,
                तहसील पुरवठा अधिकारी, %s, जि. %s

                विषय: %s – तक्रार

                महोदय/महोदया,
                मी %s, राहणार %s, जि. %s. माझा रेशन कार्ड क्रमांक %s आहे.
                रेशन दुकान: %s. मागील %s पासून ही अडचण आहे.
                माझ्या शब्दांत: "%s"
                कृपया या तक्रारीची चौकशी करून योग्य कार्यवाही करावी, ही विनंती.

                दिनांक: %s
                सही/अंगठा: ____________
                (आवाजसेतूद्वारे तयार – डेमो संदर्भ %s, सरकारकडे अद्याप पाठवलेले नाही)
                """.formatted(c.getVillage(), c.getDistrict(), issue.mr, c.getCitizenName(), c.getVillage(), c.getDistrict(),
                    card, c.getShop(), c.getDuration(), c.getOriginalStatement(), date, c.getReferenceNo());
            case "hi" -> """
                सेवा में,
                तहसील आपूर्ति अधिकारी, %s, ज़िला %s

                विषय: %s – शिकायत

                महोदय/महोदया,
                मैं %s, निवासी %s, ज़िला %s. मेरा राशन कार्ड नंबर %s है.
                राशन दुकान: %s. पिछले %s से यह समस्या है.
                मेरे शब्दों में: "%s"
                कृपया इस शिकायत की जाँच कर उचित कार्रवाई करें.

                दिनांक: %s
                हस्ताक्षर/अंगूठा: ____________
                (आवाज़सेतु द्वारा तैयार – डेमो संदर्भ %s, सरकार को अभी नहीं भेजा गया)
                """.formatted(c.getVillage(), c.getDistrict(), issue.hi, c.getCitizenName(), c.getVillage(), c.getDistrict(),
                    card, c.getShop(), c.getDuration(), c.getOriginalStatement(), date, c.getReferenceNo());
            default -> """
                To,
                The Tahsil Supply Officer, %s, District %s

                Subject: Complaint – %s

                Sir/Madam,
                I, %s, resident of %s, District %s, hold ration card number %s.
                Ration shop: %s. This problem has continued for %s.
                In my words: "%s"
                I request you to inquire into this complaint and take appropriate action.

                Date: %s
                Signature/Thumb impression: ____________
                (Prepared with AwaazSetu – demo reference %s, NOT yet submitted to government)
                """.formatted(c.getVillage(), c.getDistrict(), issue.en, c.getCitizenName(), c.getVillage(), c.getDistrict(),
                    card, c.getShop(), c.getDuration(), c.getOriginalStatement(), date, c.getReferenceNo());
        };
    }
}
