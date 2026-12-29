import com.alaataheri.invoicephone.UpdateChecker;

/** اختبارات منطق فحص التحديث الإجباري (1.1.0) بأرقام إصدار وهمية. */
public class UpdateCheckerTest {
    static int passed = 0;

    static void check(boolean cond, String name) {
        if (!cond) throw new AssertionError("FAIL: " + name);
        passed++;
    }

    public static void main(String[] args) {
        // تحليل ومقارنة أرقام الإصدار
        check(UpdateChecker.compareVersions("v1.1.0", "1.0.11") > 0, "newer minor");
        check(UpdateChecker.compareVersions("1.0.11", "v1.1.0") < 0, "older");
        check(UpdateChecker.compareVersions("v1.1.0", "1.1.0") == 0, "equal v");
        check(UpdateChecker.compareVersions("1.1", "1.1.0") == 0, "equal short");
        check(UpdateChecker.compareVersions("2.0.0", "1.9.9") > 0, "major");
        check(UpdateChecker.compareVersions("1.0.12", "1.0.11") > 0, "patch");
        check(UpdateChecker.parseVersion("v1.1.0-beta") == null, "suffix invalid");
        check(UpdateChecker.parseVersion("") == null, "empty invalid");
        check(UpdateChecker.parseVersion(null) == null, "null invalid");
        check(UpdateChecker.parseVersion("abc") == null, "text invalid");
        check(UpdateChecker.parseVersion("1..2") == null, "gap invalid");

        // قرار الإجباري/الاختياري
        check(UpdateChecker.decide("1.1.0", "v1.2.0", "إصلاحات")
                == UpdateChecker.Decision.MANDATORY, "mandatory default");
        check(UpdateChecker.decide("1.1.0", "v1.2.0", "تحديث [اختياري] خفيف")
                == UpdateChecker.Decision.OPTIONAL, "optional arabic");
        check(UpdateChecker.decide("1.1.0", "v1.2.0", "notes [Optional] here")
                == UpdateChecker.Decision.OPTIONAL, "optional english case");
        check(UpdateChecker.decide("1.1.0", "v1.1.0", "")
                == UpdateChecker.Decision.NONE, "same version none");
        check(UpdateChecker.decide("1.1.0", "v1.0.9", "")
                == UpdateChecker.Decision.NONE, "older none");
        check(UpdateChecker.decide("1.1.0", "garbage", "")
                == UpdateChecker.Decision.INVALID, "bad tag invalid");
        check(UpdateChecker.decide("1.1.0", "v1.2.0", null)
                == UpdateChecker.Decision.MANDATORY, "null body mandatory");
        check(!UpdateChecker.isOptional("اختياري دون قوسين"), "marker needs brackets");

        // استخراج رد GitHub
        String json = "{\"tag_name\":\"v1.2.0\","
                + "\"html_url\":\"https://github.com/alaataheri/Invoice-Phone-Scanner/releases/tag/v1.2.0\","
                + "\"body\":\"سطر أول\\nسطر ثانٍ \\\"مقتبس\\\"\","
                + "\"assets\":["
                + "{\"name\":\"source.zip\",\"browser_download_url\":\"https://example.com/source.zip\"},"
                + "{\"name\":\"app.apk\",\"browser_download_url\":\"https://example.com/app.apk\"}]}";
        UpdateChecker.Release r = UpdateChecker.parseRelease(json);
        check(r != null, "release parsed");
        check("v1.2.0".equals(r.tag), "tag extracted");
        check(r.body.contains("سطر أول\nسطر ثانٍ \"مقتبس\""), "body unescaped");
        check("https://example.com/app.apk".equals(r.downloadUrl()), "apk asset chosen");

        String noAssets = "{\"tag_name\":\"v1.2.0\",\"body\":\"x\","
                + "\"html_url\":\"https://example.com/rel\",\"assets\":[]}";
        check("https://example.com/rel".equals(
                UpdateChecker.parseRelease(noAssets).downloadUrl()),
                "falls back to release page");
        check(UpdateChecker.parseRelease("{\"message\":\"Not Found\"}") == null,
                "404 body rejected");
        check(UpdateChecker.parseRelease("not json") == null, "garbage rejected");
        check(UpdateChecker.parseRelease(null) == null, "null rejected");

        System.out.println("UpdateCheckerTest: " + passed + " passed");
    }
}
