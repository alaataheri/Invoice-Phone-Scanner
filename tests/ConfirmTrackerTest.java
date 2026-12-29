import com.alaataheri.invoicephone.ConfirmTracker;
import com.alaataheri.invoicephone.PhoneExtractor;
import com.alaataheri.invoicephone.PhoneExtractor.Candidate;
import java.util.Collections;
import java.util.List;

/** اختبارات تأكيد النافذة الزمنية بأرقام وهمية. تشغيل: tests/run-tests.sh */
public class ConfirmTrackerTest {
    static int pass = 0, fail = 0;

    static void expect(String name, Object got, Object expected) {
        boolean ok = expected == null ? got == null : expected.equals(got);
        if (ok) { pass++; System.out.println("PASS " + name + " -> " + got); }
        else { fail++; System.out.println("FAIL " + name + " expected=" + expected + " got=" + got); }
    }

    static String display(Candidate c) { return c == null ? null : c.display; }

    public static void main(String[] args) {
        List<Candidate> a = PhoneExtractor.extract("0501234567");
        List<Candidate> b = PhoneExtractor.extract("0559876543");
        List<Candidate> empty = Collections.emptyList();

        // مرة واحدة لا تكفي، والثانية داخل النافذة تؤكد
        ConfirmTracker t1 = new ConfirmTracker();
        expect("single sighting", display(t1.observe(a, 1000)), null);
        expect("second in window", display(t1.observe(a, 2500)), "0501234567");

        // إطار فارغ أو رقم آخر بينهما لا يصفّر العدّاد
        ConfirmTracker t2 = new ConfirmTracker();
        t2.observe(a, 0);
        t2.observe(empty, 700);
        t2.observe(b, 1400);
        expect("non-consecutive in window", display(t2.observe(a, 2100)), "0501234567");

        // بعد انتهاء النافذة لا تأكيد من المشاهدة القديمة
        ConfirmTracker t3 = new ConfirmTracker();
        t3.observe(a, 0);
        expect("expired window", display(t3.observe(a, 4500)), null);
        expect("fresh pair after expiry", display(t3.observe(a, 5200)), "0501234567");

        // مرشح وحيد عالي الثقة قرب كلمة العميل يُقبل فورًا
        List<Candidate> kw = PhoneExtractor.extract("Customer\n0501234567");
        ConfirmTracker t4 = new ConfirmTracker();
        expect("high confidence sole", display(t4.observe(kw, 0)), "0501234567");

        // عالي الثقة لكن ليس وحيدًا: يحتاج مشاهدة ثانية
        List<Candidate> two = PhoneExtractor.extract("Customer\n0501234567\n0559876543");
        ConfirmTracker t5 = new ConfirmTracker();
        expect("high confidence not sole", display(t5.observe(two, 0)), null);

        // clear يصفّر المشاهدات
        ConfirmTracker t6 = new ConfirmTracker();
        t6.observe(a, 0);
        t6.clear();
        expect("after clear", display(t6.observe(a, 500)), null);

        System.out.println("ConfirmTrackerTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
    }
}
