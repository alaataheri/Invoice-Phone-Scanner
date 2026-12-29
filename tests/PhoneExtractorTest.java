import com.alaataheri.invoicephone.PhoneExtractor;
import com.alaataheri.invoicephone.PhoneExtractor.Candidate;
import java.util.List;

/** اختبارات منطق الاستخراج بأرقام وهمية. تشغيل: tests/run-tests.sh */
public class PhoneExtractorTest {
    static int pass = 0, fail = 0;

    static void expect(String name, String ocr, String expectedDisplay) {
        List<Candidate> r = PhoneExtractor.extract(ocr);
        String got = r.isEmpty() ? null : r.get(0).display;
        boolean ok = expectedDisplay == null ? r.isEmpty()
                : expectedDisplay.equals(got);
        if (ok) { pass++; System.out.println("PASS " + name + " -> " + got); }
        else { fail++; System.out.println("FAIL " + name + " expected=" + expectedDisplay + " got=" + r); }
    }

    static void expectCount(String name, String ocr, int n) {
        List<Candidate> r = PhoneExtractor.extract(ocr);
        if (r.size() == n) { pass++; System.out.println("PASS " + name + " count=" + n); }
        else { fail++; System.out.println("FAIL " + name + " expected count=" + n + " got=" + r); }
    }

    public static void main(String[] args) {
        // صيغ سعودية
        expect("local 05", "0501234567", "0501234567");
        expect("+966", "+966501234567", "0501234567");
        expect("00966", "00966501234567", "0501234567");
        expect("966 bare", "966501234567", "0501234567");
        expect("spaces", "050 123 4567", "0501234567");
        expect("dashes", "050-123-4567", "0501234567");
        expect("+966 spaces", "+966 50 123 4567", "0501234567");
        // أرقام عربية
        expect("arabic-indic", "٠٥٠١٢٣٤٥٦٧", "0501234567");
        expect("extended arabic", "۰۵۰۱۲۳۴۵۶۷", "0501234567");
        // التباسات OCR داخل سلسلة رقمية
        expect("O for 0", "05O1234567", "0501234567");
        expect("S for 5", "0S01234567", "0501234567");
        expect("l for 1", "050l234567", "0501234567");
        expect("B for 8", "05012345B7", "0501234587");
        expect("word not number", "Volcano Chicken", null);
        // رفض أرقام الفاتورة الأخرى
        expect("tax 15", "310122334455667", null);
        expect("invoice 5", "70002", null);
        expect("order 3", "311", null);
        expect("code 6", "445566", null);
        expect("landline 011", "0112345678", null);
        expect("landline 012", "0123456789", null);
        expect("amount", "210", null);
        expect("vat amount", "27.39", null);
        expect("date time", "22/12/2026 08:53:04 PM", null);
        expect("percent", "15%", null);
        // دولي ضعيف فقط عند غياب سعودي
        expect("intl weak", "+442071234567", "+442071234567");
        expectCount("saudi beats intl", "+442071234567\n0501234567", 1);
        // كلمة مفتاحية ترفع الأولوية
        List<Candidate> kw = PhoneExtractor.extract("0509999999\nCustomer\n0501234567");
        if (!kw.isEmpty() && kw.get(0).display.equals("0501234567")) {
            pass++; System.out.println("PASS keyword priority -> " + kw.get(0));
        } else { fail++; System.out.println("FAIL keyword priority got=" + kw); }
        // مرشحان مختلفان
        expectCount("two candidates", "0501234567\n0559876543", 2);
        // محاكاة فاتورة بيتوتي كاملة بأرقام وهمية
        String invoice = String.join("\n",
                "311",
                "Baytoti",
                "22/12/2026 08:53:04 PM",
                "310122334455667",
                "70002",
                "0501234567",
                "Fried Rice 25 1",
                "Fish Fillet Tepanyaki 45 1",
                "Shrimp Tepanyaki 57 1",
                "5 6",
                "210",
                "27.39 (15%)",
                "12.22.2026 20:53 445566",
                "Delivery time/10:09 12/22/26");
        expect("baytoti invoice simulated", invoice, "0501234567");
        expectCount("baytoti only one", invoice, 1);
        // تحقق يدوي
        if (PhoneExtractor.validateManual("050 123 4567") != null) { pass++; System.out.println("PASS manual ok"); }
        else { fail++; System.out.println("FAIL manual ok"); }
        if (PhoneExtractor.validateManual("12345") == null) { pass++; System.out.println("PASS manual reject"); }
        else { fail++; System.out.println("FAIL manual reject"); }
        if (PhoneExtractor.validateManual("0112345678") == null) { pass++; System.out.println("PASS manual landline reject"); }
        else { fail++; System.out.println("FAIL manual landline reject"); }

        System.out.println("\n" + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
    }
}
