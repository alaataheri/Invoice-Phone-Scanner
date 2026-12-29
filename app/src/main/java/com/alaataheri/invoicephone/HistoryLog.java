package com.alaataheri.invoicephone;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/**
 * سجل الأرقام المعروضة (طلب أبو عيشه): كل رقم عُرض في لوحة النتيجة
 * قيد واحد بتاريخه ومصدره وشارات أفعاله (اتصال/واتساب/نسخ أو عُرض
 * فقط). منطق نقي قابل للاختبار؛ الحفظ الفعلي في تفضيلات البرنامج
 * الخاصة عبر serialize/deserialize، ولا صور في السجل أبدًا.
 * الحد الأقصى 500 قيد، والأقدم يُحذف تلقائيًا.
 */
public final class HistoryLog {

    public static final int MAX_ENTRIES = 500;

    public static final String SOURCE_CAMERA = "camera";
    public static final String SOURCE_GALLERY = "gallery";
    public static final String SOURCE_MANUAL = "manual";

    public static final class Entry {
        public final long id;
        public String number;
        public final long shownAt;
        public final String source;
        public long callAt = 0;
        public long whatsAppAt = 0;
        public String whatsAppLabel = "";
        public long copyAt = 0;

        Entry(long id, String number, long shownAt, String source) {
            this.id = id;
            this.number = number;
            this.shownAt = shownAt;
            this.source = source;
        }

        public boolean shownOnly() {
            return callAt == 0 && whatsAppAt == 0 && copyAt == 0;
        }
    }

    // الأقدم أولًا داخليًا؛ العرض يعكسها (الأحدث أولًا)
    private final List<Entry> entries = new ArrayList<>();
    private long nextId = 1;

    public int size() { return entries.size(); }

    public boolean isEmpty() { return entries.isEmpty(); }

    /** قيد جديد لعرض مؤكد واحد؛ يُحذف الأقدم إن تجاوز الحد. */
    public Entry add(String number, String source, long now) {
        Entry e = new Entry(nextId++, number, now,
                source == null ? SOURCE_CAMERA : source);
        entries.add(e);
        while (entries.size() > MAX_ENTRIES) entries.remove(0);
        return e;
    }

    public Entry byId(long id) {
        for (Entry e : entries) if (e.id == id) return e;
        return null;
    }

    /** أحدث قيد برقم معيّن (لربط نتيجة مستعادة بقيده دون تكرار). */
    public long latestIdForNumber(String number) {
        if (number == null) return -1;
        for (int i = entries.size() - 1; i >= 0; i--) {
            if (number.equals(entries.get(i).number)) return entries.get(i).id;
        }
        return -1;
    }

    /** تصحيح خانة/اختيار مرشح بديل يحدّث رقم نفس القيد. */
    public boolean updateNumber(long id, String number) {
        Entry e = byId(id);
        if (e == null || number == null || number.isEmpty()) return false;
        e.number = number;
        return true;
    }

    public boolean markCall(long id, long now) {
        Entry e = byId(id);
        if (e == null) return false;
        e.callAt = now;
        return true;
    }

    public boolean markWhatsApp(long id, long now, String label) {
        Entry e = byId(id);
        if (e == null) return false;
        e.whatsAppAt = now;
        e.whatsAppLabel = label == null ? "" : label;
        return true;
    }

    public boolean markCopy(long id, long now) {
        Entry e = byId(id);
        if (e == null) return false;
        e.copyAt = now;
        return true;
    }

    public boolean delete(long id) {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).id == id) {
                entries.remove(i);
                return true;
            }
        }
        return false;
    }

    public void clear() { entries.clear(); }

    /** الأحدث أولًا، مع بحث برقم جزئي (خانات فقط تُقارن). */
    public List<Entry> newestFirst(String query) {
        String digits = query == null ? "" : query.replaceAll("[^0-9]", "");
        List<Entry> out = new ArrayList<>();
        for (int i = entries.size() - 1; i >= 0; i--) {
            Entry e = entries.get(i);
            if (digits.isEmpty()
                    || e.number.replaceAll("[^0-9]", "").contains(digits)) {
                out.add(e);
            }
        }
        return out;
    }

    // ---------- حفظ/استرجاع نصي (سطر لكل قيد، حقول مفصولة بـ|) ----------

    public String serialize() {
        StringBuilder b = new StringBuilder();
        for (Entry e : entries) {
            if (b.length() > 0) b.append('\n');
            b.append(e.id).append('|')
                    .append(enc(e.number)).append('|')
                    .append(e.shownAt).append('|')
                    .append(enc(e.source)).append('|')
                    .append(e.callAt).append('|')
                    .append(e.whatsAppAt).append('|')
                    .append(enc(e.whatsAppLabel)).append('|')
                    .append(e.copyAt);
        }
        return b.toString();
    }

    /** استرجاع متسامح: الأسطر التالفة تُتجاهل، والحد يُفرض من جديد. */
    public static HistoryLog deserialize(String data) {
        HistoryLog log = new HistoryLog();
        if (data == null || data.isEmpty()) return log;
        for (String line : data.split("\n")) {
            if (line.trim().isEmpty()) continue;
            String[] f = line.split("\\|", -1);
            if (f.length < 8) continue;
            try {
                Entry e = new Entry(Long.parseLong(f[0]), dec(f[1]),
                        Long.parseLong(f[2]), dec(f[3]));
                e.callAt = Long.parseLong(f[4]);
                e.whatsAppAt = Long.parseLong(f[5]);
                e.whatsAppLabel = dec(f[6]);
                e.copyAt = Long.parseLong(f[7]);
                if (e.number == null || e.number.isEmpty()) continue;
                log.entries.add(e);
                if (e.id >= log.nextId) log.nextId = e.id + 1;
            } catch (NumberFormatException ignored) { }
        }
        while (log.entries.size() > MAX_ENTRIES) log.entries.remove(0);
        return log;
    }

    private static String enc(String s) {
        if (s == null) return "";
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return s;
        }
    }

    private static String dec(String s) {
        if (s == null) return "";
        try {
            return URLDecoder.decode(s, "UTF-8");
        } catch (Exception e) {
            return s;
        }
    }
}
