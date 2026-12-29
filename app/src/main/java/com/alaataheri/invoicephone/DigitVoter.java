package com.alaataheri.invoicephone;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * تصويت خانة-بخانة بين قراءات OCR متعددة لرقم سعودي من عشر خانات.
 *
 * لماذا: خانات 6 و8 و9 تتلخبط بين المعالجات (إطار كامل / تباين / حدّة)،
 * وكل معالجة تخطئ بطريقة مختلفة، فأغلبية القراءات على كل خانة تصحّح
 * اللخبطة، والخانة التي لم تُجمع عليها القراءات تُعلَّم «غير مؤكدة»
 * لتظهر محذّرة في لوحة النتيجة فيراجعها المستخدم في الصورة المكبّرة.
 *
 * السرعة: قراءتان متطابقتان تمامًا تُحسمان فورًا دون انتظار. إن اختلفت
 * القراءات تُجمع حتى MAX_READINGS قراءات أو WINDOW_MS من أول قراءة،
 * ثم يُحسم بالأغلبية. قراءة وحيدة لا تُعرض أبدًا (تنتهي بصمت بعد
 * STALE_MS) حتى لا يظهر رقم بعد أن انتقل المستخدم لفاتورة أخرى.
 *
 * القراءات المتشابهة فقط تصوّت معًا (اختلاف ≤ MAX_DIFF خانات عن أول
 * قراءة في المجموعة) حتى لا يندمج رقما عميلين مختلفين في رقم هجين؛
 * الرقم المختلف كليًا يبدأ مجموعة مستقلة تنافس على الحسم.
 */
public final class DigitVoter {

    static final int MAX_READINGS = 4;
    static final long WINDOW_MS = 2000;
    static final long STALE_MS = 4000;
    static final int MAX_DIFF = 3;
    static final int DIGITS = 10;

    /** نتيجة الحسم: الرقم، والخانات غير المجمع عليها، وعدد القراءات. */
    public static final class Result {
        public final String display;
        public final boolean[] uncertain;
        public final int readings;

        Result(String display, boolean[] uncertain, int readings) {
            this.display = display;
            this.uncertain = uncertain;
            this.readings = readings;
        }

        public boolean hasUncertain() {
            for (boolean u : uncertain) if (u) return true;
            return false;
        }
    }

    private static final class Cluster {
        final List<String> readings = new ArrayList<>();
        final long firstAt;

        Cluster(String first, long at) {
            readings.add(first);
            firstAt = at;
        }
    }

    private final List<Cluster> clusters = new ArrayList<>();

    /**
     * تطبيع قراءة إلى 05xxxxxxxx أو null إن لم تكن رقمًا سعوديًا.
     * يقبل 05… و9665… و009665… و5… (تسع خانات سقط صفرها).
     */
    public static String normalize(String raw) {
        if (raw == null) return null;
        String d = PhoneExtractor.normalizeDigits(raw).replaceAll("[^0-9]", "");
        if (d.length() == 10 && d.startsWith("05")) return d;
        if (d.length() == 12 && d.startsWith("9665")) return "0" + d.substring(3);
        if (d.length() == 14 && d.startsWith("009665")) return "0" + d.substring(5);
        if (d.length() == 9 && d.startsWith("5")) return "0" + d;
        return null;
    }

    private static int diff(String a, String b) {
        int n = 0;
        for (int i = 0; i < DIGITS; i++) if (a.charAt(i) != b.charAt(i)) n++;
        return n;
    }

    /**
     * تسجيل قراءة واحدة. يرجع نتيجة محسومة إن اكتمل الحسم، وإلا null.
     * قراءة غير سعودية/مشوّهة تُتجاهل ولا تفسد التصويت الجاري.
     */
    public synchronized Result observe(String raw, long now) {
        prune(now);
        String reading = normalize(raw);
        if (reading == null) return null;
        Cluster target = null;
        for (Cluster c : clusters) {
            if (diff(c.readings.get(0), reading) <= MAX_DIFF) {
                target = c;
                break;
            }
        }
        if (target == null) {
            target = new Cluster(reading, now);
            clusters.add(target);
        } else {
            target.readings.add(reading);
        }
        // قراءتان متطابقتان تمامًا: حسم فوري دون انتظار بقية النافذة
        int identical = 0;
        for (String r : target.readings) if (r.equals(reading)) identical++;
        if (identical >= 2) return decide(target);
        // اختلفت القراءات: اكتمل العدد أو انتهت النافذة
        if (target.readings.size() >= MAX_READINGS
                || now - target.firstAt >= WINDOW_MS) {
            return decide(target);
        }
        return null;
    }

    /**
     * حسم عند انتهاء النافذة دون قراءة جديدة (يستدعيه مؤقّت في الواجهة):
     * أفضل مجموعة فيها قراءتان فأكثر تُحسم بالأغلبية، والوحيدة تُترك
     * لتنتهي بصمت. يرجع null إن لم يحن الحسم بعد.
     */
    public synchronized Result expire(long now) {
        prune(now);
        Cluster best = null;
        for (Cluster c : clusters) {
            if (c.readings.size() >= 2 && now - c.firstAt >= WINDOW_MS) {
                if (best == null || c.readings.size() > best.readings.size()) {
                    best = c;
                }
            }
        }
        return best == null ? null : decide(best);
    }

    /** هل توجد قراءات معلّقة تستحق مؤقّت حسم؟ */
    public synchronized boolean hasPending() {
        for (Cluster c : clusters) if (c.readings.size() >= 2) return true;
        return false;
    }

    private Result decide(Cluster cluster) {
        clusters.clear();
        StringBuilder out = new StringBuilder(DIGITS);
        boolean[] uncertain = new boolean[DIGITS];
        for (int i = 0; i < DIGITS; i++) {
            int[] votes = new int[10];
            for (String r : cluster.readings) votes[r.charAt(i) - '0']++;
            int bestDigit = cluster.readings.get(0).charAt(i) - '0';
            int bestVotes = -1;
            boolean tie = false;
            for (int d = 0; d < 10; d++) {
                if (votes[d] > bestVotes) {
                    bestVotes = votes[d];
                    bestDigit = d;
                    tie = false;
                } else if (votes[d] == bestVotes && votes[d] > 0) {
                    tie = true;
                }
            }
            // تعادل: خانة أول قراءة، وتُعلَّم غير مؤكدة حتمًا
            if (tie) bestDigit = cluster.readings.get(0).charAt(i) - '0';
            out.append((char) ('0' + bestDigit));
            uncertain[i] = bestVotes < cluster.readings.size();
        }
        return new Result(out.toString(), uncertain, cluster.readings.size());
    }

    private void prune(long now) {
        Iterator<Cluster> it = clusters.iterator();
        while (it.hasNext()) {
            if (now - it.next().firstAt > STALE_MS) it.remove();
        }
    }

    public synchronized void clear() {
        clusters.clear();
    }
}
