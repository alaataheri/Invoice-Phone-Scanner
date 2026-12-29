package com.alaataheri.invoicephone;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * تصدير/استيراد بيانات البرنامج ملف JSON واحدًا نقيًا قابلًا للاختبار:
 * كل التفضيلات (جملة الواتساب والإعدادات وسجل الأرقام وآخر فاتورة)
 * بأنواعها، وصورة الرقم المقصوصة لآخر فاتورة Base64 إن وُجدت.
 * لازم عند الانتقال لتوقيع جديد لأن حذف النسخة القديمة يمحو بياناتها.
 */
public final class DataBackup {

    public static final String APP_ID = "com.alaataheri.invoicephone";
    public static final int BACKUP_VERSION = 1;

    /** نتيجة فك ملف الاستيراد. */
    public static final class Data {
        public final Map<String, Object> prefs;
        public final String lastCropPngBase64;

        Data(Map<String, Object> prefs, String lastCropPngBase64) {
            this.prefs = prefs;
            this.lastCropPngBase64 = lastCropPngBase64;
        }
    }

    private DataBackup() {}

    public static String encode(Map<String, ?> prefs, String lastCropPngBase64,
                                long exportedAt) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("app", APP_ID);
        root.put("backupVersion", BACKUP_VERSION);
        root.put("exportedAt", exportedAt);
        Map<String, Object> copy = new LinkedHashMap<>();
        if (prefs != null) {
            for (Map.Entry<String, ?> e : prefs.entrySet()) {
                Object v = e.getValue();
                if (v instanceof String || v instanceof Boolean
                        || v instanceof Integer || v instanceof Long) {
                    copy.put(e.getKey(), v);
                }
            }
        }
        root.put("prefs", copy);
        if (lastCropPngBase64 != null && !lastCropPngBase64.isEmpty()) {
            root.put("lastCropPngBase64", lastCropPngBase64);
        }
        return JsonMini.write(root);
    }

    /** يرمي IllegalArgumentException إن لم يكن الملف نسخة صالحة منا. */
    public static Data decode(String json) {
        Object root = JsonMini.parse(json);
        if (!(root instanceof Map)) {
            throw new IllegalArgumentException("not an object");
        }
        Map<?, ?> map = (Map<?, ?>) root;
        if (!APP_ID.equals(map.get("app"))) {
            throw new IllegalArgumentException("wrong app");
        }
        Object prefsObj = map.get("prefs");
        if (!(prefsObj instanceof Map)) {
            throw new IllegalArgumentException("missing prefs");
        }
        Map<String, Object> prefs = new LinkedHashMap<>();
        for (Map.Entry<?, ?> e : ((Map<?, ?>) prefsObj).entrySet()) {
            Object v = e.getValue();
            if (v instanceof String || v instanceof Boolean) {
                prefs.put(String.valueOf(e.getKey()), v);
            } else if (v instanceof Double) {
                double d = (Double) v;
                if (d == Math.rint(d) && Math.abs(d) <= Integer.MAX_VALUE) {
                    prefs.put(String.valueOf(e.getKey()), (int) d);
                }
            }
        }
        Object crop = map.get("lastCropPngBase64");
        return new Data(prefs, crop instanceof String ? (String) crop : null);
    }
}
