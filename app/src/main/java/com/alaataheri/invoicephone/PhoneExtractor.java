package com.alaataheri.invoicephone;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * منطق استخراج رقم جوال العميل من نص OCR — ملف مستقل سهل الضبط.
 * مضبوط على فاتورة بيتوتي: الرقم تحت «العميل» بصيغة 05xxxxxxxx (١٠ خانات متصلة)،
 * وبقية أرقام الفاتورة (ضريبي ١٥ خانة، فاتورة ٥، طلب ٣، كود ٦، مجاميع، تاريخ)
 * لا تطابق أي نمط مقبول فتُرفض تلقائيًا.
 */
public final class PhoneExtractor {

    private PhoneExtractor() {}

    public static final class Candidate {
        /** الصيغة الدولية دون + : 9665xxxxxxxx للسعودي */
        public final String international;
        /** صيغة العرض المحلية: 05xxxxxxxx للسعودي، +... لغيره */
        public final String display;
        public final int score;
        public final boolean saudi;

        Candidate(String international, String display, int score, boolean saudi) {
            this.international = international;
            this.display = display;
            this.score = score;
            this.saudi = saudi;
        }

        @Override public String toString() { return display + "(" + score + ")"; }
    }

    // كلمات ترفع أولوية رقم قريب منها (نفس السطر أو السطر السابق)
    private static final String[] KEYWORDS = {
            "mobile", "phone", "tel", "customer", "cell", "whatsapp", "contact",
            "جوال", "هاتف", "العميل", "عميل", "اتصال", "تواصل"
    };

    // سلسلة رقمية محتملة: تبدأ برقم أو + وتحتوي أرقامًا وفواصل خفيفة
    private static final Pattern RUN =
            Pattern.compile("\\+?[0-9][0-9 \\t\\-().]{5,}[0-9]");

    /** تطبيع الأرقام العربية المشرقية والمغربية الممتدة والعريضة إلى لاتينية */
    public static String normalizeDigits(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '٠' && c <= '٩') c = (char) ('0' + (c - '٠'));        // ٠-٩
            else if (c >= '۰' && c <= '۹') c = (char) ('0' + (c - '۰'));   // ۰-۹
            else if (c >= '０' && c <= '９') c = (char) ('0' + (c - '０')); // ０-９
            b.append(c);
        }
        return b.toString();
    }

    /**
     * إصلاح التباسات OCR داخل رمز رقمي غالب: 0/O, 5/S, 1/l, 8/B, 2/Z, 6/G.
     * لا يعمل إلا على رمز أغلبه أرقام وطوله قريب من طول رقم جوال،
     * فلا يحوّل كلمات عادية إلى أرقام.
     */
    static String fixConfusionsInLine(String line) {
        String[] tokens = line.split("(?<=\\s)|(?=\\s)");
        StringBuilder out = new StringBuilder();
        for (String tok : tokens) {
            out.append(fixToken(tok));
        }
        return out.toString();
    }

    private static String fixToken(String tok) {
        String core = tok.replaceAll("[\\-().]", "");
        int digits = 0, confusable = 0;
        for (int i = 0; i < core.length(); i++) {
            char c = core.charAt(i);
            if (Character.isDigit(c) || c == '+') digits++;
            else if ("OoQqSsIl|!BbZzGg".indexOf(c) >= 0) confusable++;
            else return tok; // حرف غير قابل للالتباس: كلمة عادية، اتركها
        }
        // رمز رقمي غالب بطول رقم جوال محتمل فقط
        if (digits < 7 || confusable == 0 || confusable > 3) return tok;
        if (core.length() < 9 || core.length() > 15) return tok;
        StringBuilder b = new StringBuilder(tok.length());
        for (int i = 0; i < tok.length(); i++) {
            char c = tok.charAt(i);
            switch (c) {
                case 'O': case 'o': case 'Q': case 'q': b.append('0'); break;
                case 'S': case 's': b.append('5'); break;
                case 'I': case 'l': case '|': case '!': b.append('1'); break;
                case 'B': case 'b': b.append('8'); break;
                case 'Z': case 'z': b.append('2'); break;
                case 'G': case 'g': b.append('6'); break;
                default: b.append(c);
            }
        }
        return b.toString();
    }

    /** استخراج كل المرشحين من نص OCR كامل، مرتبين بالأولوية تنازليًا */
    public static List<Candidate> extract(String ocrText) {
        Map<String, Candidate> byIntl = new LinkedHashMap<>();
        if (ocrText == null) return new ArrayList<>();
        String[] lines = normalizeDigits(ocrText).split("\\r?\\n");
        for (int i = 0; i < lines.length; i++) {
            String line = fixConfusionsInLine(lines[i]);
            boolean keyword = hasKeyword(lines[i]) || (i > 0 && hasKeyword(lines[i - 1]));
            Matcher m = RUN.matcher(line);
            while (m.find()) {
                Candidate c = classify(m.group(), keyword);
                if (c == null) continue;
                Candidate old = byIntl.get(c.international);
                if (old == null || c.score > old.score) byIntl.put(c.international, c);
            }
            // مسح بالرموز: يلتقط الرقم حتى لو جاوره رقم آخر في السطر نفسه،
            // ويجمع أجزاء مفصولة بمسافات (050 123 4567) إن شكّلت رقمًا صالحًا
            String[] toks = line.trim().split("\\s+");
            for (int a = 0; a < toks.length; a++) {
                StringBuilder joined = new StringBuilder();
                for (int b = a; b < Math.min(toks.length, a + 4); b++) {
                    if (b > a) joined.append(' ');
                    joined.append(toks[b].replaceAll("^[^0-9+]+|[^0-9]+$", ""));
                    Candidate c = classify(joined.toString(), keyword);
                    if (c != null && c.saudi) {
                        Candidate old = byIntl.get(c.international);
                        if (old == null || c.score > old.score) byIntl.put(c.international, c);
                    }
                }
            }
        }
        List<Candidate> list = new ArrayList<>(byIntl.values());
        // إن وُجد سعودي، أسقط الدولي الضعيف
        boolean hasSaudi = false;
        for (Candidate c : list) if (c.saudi) { hasSaudi = true; break; }
        if (hasSaudi) list.removeIf(c -> !c.saudi);
        list.sort((a, b) -> Integer.compare(b.score, a.score));
        return list;
    }

    private static boolean hasKeyword(String line) {
        String l = line.toLowerCase(Locale.ROOT);
        for (String k : KEYWORDS) if (l.contains(k)) return true;
        return false;
    }

    /** تصنيف سلسلة رقمية واحدة؛ null = مرفوضة (طلب/فاتورة/ضريبي/ثابت/مبلغ...) */
    static Candidate classify(String raw, boolean keywordNear) {
        boolean plus = raw.trim().startsWith("+");
        String d = raw.replaceAll("[^0-9]", "");
        int boost = keywordNear ? 20 : 0;

        // سعودي بصيغه الكاملة
        if (d.length() == 10 && d.startsWith("05")) {
            return new Candidate("966" + d.substring(1), d, 100 + boost, true);
        }
        if (d.length() == 12 && d.startsWith("9665")) {
            return new Candidate(d, "0" + d.substring(3), 100 + boost, true);
        }
        if (d.length() == 14 && d.startsWith("009665")) {
            String intl = d.substring(2);
            return new Candidate(intl, "0" + intl.substring(3), 100 + boost, true);
        }
        // 9 خانات تبدأ بـ5: غالبًا سقط الصفر في OCR — مرشح أضعف
        if (d.length() == 9 && d.startsWith("5")) {
            return new Candidate("966" + d, "0" + d, 55 + boost, true);
        }
        // هاتف ثابت سعودي 011/012/... يُرفض صراحة
        if ((d.length() == 9 || d.length() == 10) && d.startsWith("01")) return null;
        // دولي صريح بـ+ فقط، مرشح ضعيف
        if (plus && d.length() >= 8 && d.length() <= 15 && !d.startsWith("9661")) {
            return new Candidate(d, "+" + d, 30 + boost, false);
        }
        // كل ما عداه مرفوض: ضريبي 15، فاتورة 5، طلب 3، كود 6، مجاميع، تواريخ
        return null;
    }

    /**
     * التحقق من رقم أدخله/عدّله المستخدم يدويًا.
     * يرجع المرشح المنظّم أو null إن كان غير صالح.
     */
    public static Candidate validateManual(String input) {
        if (input == null) return null;
        String s = normalizeDigits(input).trim();
        if (s.isEmpty()) return null;
        Candidate c = classify(s, false);
        if (c != null) return c;
        // إدخال دولي دون + بصيغة 9665... عولج أعلاه؛ غيره مرفوض
        return null;
    }
}
