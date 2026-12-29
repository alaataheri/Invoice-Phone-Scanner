import com.alaataheri.invoicephone.DataBackup;

import java.util.LinkedHashMap;
import java.util.Map;

/** اختبارات تصدير/استيراد البيانات (1.1.0) ببيانات وهمية فقط. */
public class DataBackupTest {
    static int passed = 0;

    static void check(boolean cond, String name) {
        if (!cond) throw new AssertionError("FAIL: " + name);
        passed++;
    }

    static void checkThrows(Runnable r, String name) {
        try {
            r.run();
        } catch (IllegalArgumentException e) {
            passed++;
            return;
        }
        throw new AssertionError("FAIL (no throw): " + name);
    }

    public static void main(String[] args) {
        Map<String, Object> prefs = new LinkedHashMap<>();
        prefs.put("lang", "ar");
        prefs.put("wa_message", "سلام \"مقتبس\"\nسطر ثانٍ 📍");
        prefs.put("direct_call", true);
        prefs.put("show_number_image", false);
        prefs.put("last_number", "0500000000");
        prefs.put("last_uncertain", 32);
        prefs.put("history_log", "1|0500000000|123|camera|0|0||0");

        String json = DataBackup.encode(prefs, "aGVsbG8=", 123456789L);
        DataBackup.Data back = DataBackup.decode(json);
        check("ar".equals(back.prefs.get("lang")), "lang roundtrip");
        check("سلام \"مقتبس\"\nسطر ثانٍ 📍".equals(back.prefs.get("wa_message")),
                "message roundtrip quotes/newline/emoji");
        check(Boolean.TRUE.equals(back.prefs.get("direct_call")), "bool true");
        check(Boolean.FALSE.equals(back.prefs.get("show_number_image")), "bool false");
        check(Integer.valueOf(32).equals(back.prefs.get("last_uncertain")), "int");
        check("0500000000".equals(back.prefs.get("last_number")), "last number");
        check("aGVsbG8=".equals(back.lastCropPngBase64), "crop base64");

        // بلا صورة قصّ
        DataBackup.Data noCrop = DataBackup.decode(
                DataBackup.encode(prefs, null, 1L));
        check(noCrop.lastCropPngBase64 == null, "no crop null");

        // أنواع غير مدعومة لا تُصدَّر
        Map<String, Object> odd = new LinkedHashMap<>();
        odd.put("ok", "x");
        odd.put("bad", new Object());
        DataBackup.Data oddBack = DataBackup.decode(
                DataBackup.encode(odd, null, 1L));
        check(oddBack.prefs.containsKey("ok")
                && !oddBack.prefs.containsKey("bad"), "unsupported skipped");

        // ملفات غير صالحة تُرفض
        checkThrows(() -> DataBackup.decode("not json"), "garbage");
        checkThrows(() -> DataBackup.decode("{}"), "empty object");
        checkThrows(() -> DataBackup.decode(
                "{\"app\":\"other.app\",\"prefs\":{}}"), "wrong app");
        checkThrows(() -> DataBackup.decode(
                "{\"app\":\"com.alaataheri.invoicephone\"}"), "missing prefs");
        checkThrows(() -> DataBackup.decode("[1,2]"), "array root");

        System.out.println("DataBackupTest: " + passed + " passed");
    }
}
