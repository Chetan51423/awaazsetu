package in.awaazsetu.dialog;

import java.util.Map;

/** All spoken/displayed prompts in Marathi (mr), Hindi (hi) and English (en). */
public final class Msg {
    private Msg() {}

    private static final Map<String, String[]> M = Map.ofEntries(
        // key -> {mr, hi, en}
        Map.entry("greet", new String[]{
            "नमस्कार! मी आवाजसेतू. रेशनबद्दल काय अडचण आहे? बोलून सांगा.",
            "नमस्ते! मैं आवाज़सेतु हूँ. राशन से जुड़ी क्या समस्या है? बोलकर बताइए.",
            "Namaste! I am AwaazSetu. What problem are you facing with your ration? Just tell me."}),
        Map.entry("issue_unclear", new String[]{
            "माफ करा, नीट समजले नाही. उदाहरण: 'दोन महिने रेशन मिळाले नाही' किंवा 'अंगठा लागत नाही'.",
            "माफ़ कीजिए, ठीक से समझ नहीं आया. जैसे: 'दो महीने से राशन नहीं मिला' या 'अंगूठा नहीं लग रहा'.",
            "Sorry, I didn't understand. For example: 'I have not got ration for two months' or 'my fingerprint is not working'."}),
        Map.entry("issue_ok", new String[]{
            "समजले: %s. आता काही सोपे प्रश्न विचारतो.",
            "समझ गया: %s. अब कुछ आसान सवाल पूछता हूँ.",
            "Understood: %s. I will ask a few simple questions."}),
        Map.entry("ask_name", new String[]{"तुमचे पूर्ण नाव सांगा.", "अपना पूरा नाम बताइए.", "Please tell me your full name."}),
        Map.entry("ask_district", new String[]{"तुमचा जिल्हा कोणता?", "आपका ज़िला कौन सा है?", "Which district do you live in?"}),
        Map.entry("ask_village", new String[]{"तुमचे गाव किंवा शहर कोणते?", "आपका गाँव या शहर कौन सा है?", "Which village or town?"}),
        Map.entry("ask_shop", new String[]{
            "रेशन दुकानाचे नाव किंवा दुकानदाराचे नाव सांगा. माहीत नसेल तर 'माहीत नाही' म्हणा.",
            "राशन दुकान या दुकानदार का नाम बताइए. पता न हो तो 'पता नहीं' कहिए.",
            "Tell me the ration shop or dealer name. If you don't know, say 'don't know'."}),
        Map.entry("ask_duration", new String[]{
            "ही अडचण किती महिन्यांपासून आहे?", "यह समस्या कितने महीनों से है?", "Since how many months has this problem been happening?"}),
        Map.entry("ask_card", new String[]{
            "रेशन कार्ड नंबरचे शेवटचे चार अंक सांगा.", "राशन कार्ड नंबर के आखिरी चार अंक बताइए.", "Tell me the last four digits of your ration card number."}),
        Map.entry("card_invalid", new String[]{
            "मला चार अंक ऐकू आले नाहीत. कृपया एक-एक अंक हळू सांगा, उदा. 'चार सात एक दोन'.",
            "मुझे चार अंक सुनाई नहीं दिए. कृपया एक-एक अंक धीरे बोलिए, जैसे 'चार सात एक दो'.",
            "I did not hear four digits. Please say each digit slowly, like 'four seven one two'."}),
        Map.entry("low_conf", new String[]{
            "आवाज नीट ऐकू आला नाही. कृपया मोबाईल जवळ धरून पुन्हा सांगा.",
            "आवाज़ साफ़ सुनाई नहीं दी. कृपया फ़ोन पास रखकर दोबारा बोलिए.",
            "I could not hear clearly. Please hold the phone closer and say it again."}),
        Map.entry("review", new String[]{
            "तुमची तक्रार: %s. नाव %s, जिल्हा %s, गाव %s, दुकान %s, कालावधी %s, कार्डचे शेवटचे अंक %s. ही माहिती बरोबर आहे का? 'हो', 'बदला' किंवा 'रद्द करा' म्हणा.",
            "आपकी शिकायत: %s. नाम %s, ज़िला %s, गाँव %s, दुकान %s, अवधि %s, कार्ड के आखिरी अंक %s. क्या यह जानकारी सही है? 'हाँ', 'बदलो' या 'रद्द करो' कहिए.",
            "Your complaint: %s. Name %s, district %s, village %s, shop %s, duration %s, card last digits %s. Is this correct? Say 'yes', 'change' or 'cancel'."}),
        Map.entry("review_unclear", new String[]{
            "कृपया फक्त 'हो', 'बदला' किंवा 'रद्द करा' म्हणा.", "कृपया सिर्फ़ 'हाँ', 'बदलो' या 'रद्द करो' कहिए.", "Please say only 'yes', 'change' or 'cancel'."}),
        Map.entry("which_field", new String[]{
            "काय बदलायचे आहे? नाव, जिल्हा, गाव, दुकान, कालावधी की कार्ड नंबर?",
            "क्या बदलना है? नाम, ज़िला, गाँव, दुकान, अवधि या कार्ड नंबर?",
            "What should I change? Name, district, village, shop, duration or card number?"}),
        Map.entry("cancelled", new String[]{
            "तक्रार रद्द केली. काहीही पाठवले नाही. पुन्हा सुरू करण्यासाठी माईक दाबा.",
            "शिकायत रद्द कर दी. कुछ भी नहीं भेजा गया. फिर से शुरू करने के लिए माइक दबाइए.",
            "Complaint cancelled. Nothing was sent. Press the mic to start again."}),
        Map.entry("saved", new String[]{
            "तुमची तक्रार तयार आहे. डेमो संदर्भ क्रमांक %s. हा सिम्युलेटेड क्रमांक आहे. अधिकृत तक्रारीसाठी 1967 किंवा 1800-22-4950 वर कॉल करा, किंवा तयार पत्र पुरवठा कार्यालयात द्या.",
            "आपकी शिकायत तैयार है. डेमो संदर्भ संख्या %s. यह सिम्युलेटेड नंबर है. आधिकारिक शिकायत के लिए 1967 या 1800-22-4950 पर कॉल करें, या तैयार पत्र आपूर्ति कार्यालय में दें.",
            "Your complaint is ready. Demo reference number %s. This is a SIMULATED number. For an official complaint call 1967 or 1800-22-4950, or give the prepared letter to the supply office."}),
        Map.entry("help", new String[]{
            "तुमची रेशनची अडचण तुमच्या शब्दांत सांगा. कधीही 'पुन्हा सुरू' म्हणू शकता. जुनी तक्रार पाहण्यासाठी 'तक्रार स्थिती' म्हणा.",
            "अपनी राशन की समस्या अपने शब्दों में बताइए. कभी भी 'फिर से शुरू' कह सकते हैं. पुरानी शिकायत देखने के लिए 'शिकायत स्थिति' कहिए.",
            "Describe your ration problem in your own words. Say 'restart' anytime. Say 'complaint status' to track an old complaint."}),
        Map.entry("ask_ref", new String[]{
            "तक्रारीचा संदर्भ क्रमांक सांगा, उदा. 'ए डब्ल्यू झेड एक'. किंवा फक्त शेवटचा अंक सांगा.",
            "शिकायत का संदर्भ नंबर बताइए, या सिर्फ़ आखिरी अंक बोलिए.",
            "Tell me your complaint reference number, or just its last number."}),
        Map.entry("ref_not_found", new String[]{
            "हा क्रमांक सापडला नाही. कृपया पुन्हा सांगा.", "यह नंबर नहीं मिला. कृपया दोबारा बताइए.", "I could not find that number. Please say it again."}),
        Map.entry("status", new String[]{
            "तक्रार %s: स्थिती '%s' (डेमो). तयार केली: %s. पुढील पाठपुरावा 1967 हेल्पलाइनवर करा.",
            "शिकायत %s: स्थिति '%s' (डेमो). बनाई गई: %s. आगे की जानकारी 1967 हेल्पलाइन पर लें.",
            "Complaint %s: status '%s' (demo). Created: %s. Follow up on the 1967 helpline."}),
        Map.entry("restart", new String[]{
            "ठीक आहे, पुन्हा सुरू करूया. रेशनबद्दल काय अडचण आहे?", "ठीक है, फिर से शुरू करते हैं. राशन की क्या समस्या है?", "Okay, let's start again. What is your ration problem?"}),
        Map.entry("unknown", new String[]{"माहीत नाही", "पता नहीं", "not known"})
    );

    public static String get(String key, String lang, Object... args) {
        String[] v = M.get(key);
        int i = switch (lang) { case "mr" -> 0; case "hi" -> 1; default -> 2; };
        return args.length == 0 ? v[i] : String.format(v[i], args);
    }
}
