package com.alaataheri.invoicephone;

import java.util.List;
import java.util.Map;

/**
 * منطق فحص التحديث من GitHub Releases نقيًا قابلًا للاختبار:
 * مقارنة أرقام إصدار بصيغة vX.Y.Z، وقرار الإجباري/الاختياري من
 * نص وصف الإصدار، واستخراج حقول الرد. الشبكة نفسها في MainActivity،
 * وأي فشل فيها يعني لا حجب أبدًا (fail open).
 */
public final class UpdateChecker {

    public enum Decision { NONE, OPTIONAL, MANDATORY, INVALID }

    /** بيانات أحدث إصدار كما جاءت من GitHub. */
    public static final class Release {
        public final String tag;
        public final String body;
        public final String htmlUrl;
        public final String apkUrl;

        Release(String tag, String body, String htmlUrl, String apkUrl) {
            this.tag = tag;
            this.body = body == null ? "" : body;
            this.htmlUrl = htmlUrl;
            this.apkUrl = apkUrl;
        }

        /** رابط التحميل: ملف APK من المرفقات، وإلا صفحة الإصدار. */
        public String downloadUrl() {
            if (apkUrl != null && !apkUrl.isEmpty()) return apkUrl;
            return htmlUrl;
        }
    }

    private UpdateChecker() {}

    /** "v1.2.3" أو "1.2.3" -> {1,2,3}، وغير الصالح -> null. */
    public static int[] parseVersion(String version) {
        if (version == null) return null;
        String v = version.trim();
        if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
        if (v.isEmpty()) return null;
        String[] parts = v.split("\\.", -1);
        if (parts.length == 0 || parts.length > 4) return null;
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i].trim();
            if (p.isEmpty() || p.length() > 9) return null;
            for (int j = 0; j < p.length(); j++) {
                if (!Character.isDigit(p.charAt(j))) return null;
            }
            out[i] = Integer.parseInt(p);
        }
        return out;
    }

    /** موجب إن a أحدث من b، سالب إن أقدم، صفر إن تساويا. */
    public static int compareVersions(String a, String b) {
        int[] va = parseVersion(a);
        int[] vb = parseVersion(b);
        if (va == null || vb == null) return 0;
        int n = Math.max(va.length, vb.length);
        for (int i = 0; i < n; i++) {
            int x = i < va.length ? va[i] : 0;
            int y = i < vb.length ? vb[i] : 0;
            if (x != y) return x < y ? -1 : 1;
        }
        return 0;
    }

    /** التحديث اختياري فقط إن كتب أبو عيشه العلامة في وصف الإصدار. */
    public static boolean isOptional(String body) {
        if (body == null) return false;
        return body.contains("[اختياري]")
                || body.toLowerCase(java.util.Locale.ROOT).contains("[optional]");
    }

    /**
     * قرار التحديث: أحدث من الحالي = إجباري ما لم يحمل وصفُه علامة
     * الاختياري؛ مساوٍ/أقدم = لا شيء؛ رقم غير صالح = INVALID
     * ويُعامل عند الفتح كلا شيء (لا حجب عند أي خلل).
     */
    public static Decision decide(String currentVersion, String latestTag,
                                  String body) {
        if (parseVersion(currentVersion) == null
                || parseVersion(latestTag) == null) {
            return Decision.INVALID;
        }
        if (compareVersions(latestTag, currentVersion) <= 0) {
            return Decision.NONE;
        }
        return isOptional(body) ? Decision.OPTIONAL : Decision.MANDATORY;
    }

    /** استخراج حقول رد releases/latest؛ null عند أي نقص/تلف. */
    public static Release parseRelease(String json) {
        Object root;
        try {
            root = JsonMini.parse(json);
        } catch (RuntimeException e) {
            return null;
        }
        if (!(root instanceof Map)) return null;
        Map<?, ?> map = (Map<?, ?>) root;
        String tag = asString(map.get("tag_name"));
        if (tag == null || parseVersion(tag) == null) return null;
        String body = asString(map.get("body"));
        String htmlUrl = asString(map.get("html_url"));
        String apkUrl = null;
        Object assets = map.get("assets");
        if (assets instanceof List) {
            for (Object item : (List<?>) assets) {
                if (!(item instanceof Map)) continue;
                String url = asString(((Map<?, ?>) item)
                        .get("browser_download_url"));
                if (url == null) continue;
                String path = url.split("\\?", 2)[0].toLowerCase(
                        java.util.Locale.ROOT);
                if (path.endsWith(".apk")) { apkUrl = url; break; }
            }
        }
        return new Release(tag, body, htmlUrl, apkUrl);
    }

    private static String asString(Object v) {
        return v instanceof String ? (String) v : null;
    }
}
