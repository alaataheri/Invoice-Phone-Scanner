import com.alaataheri.invoicephone.DigitVoter;

/** اختبارات تصويت الخانات بأرقام وهمية. تشغيل: tests/run-tests.sh */
public class DigitVoterTest {
    static int pass = 0, fail = 0;

    static void expect(String name, Object got, Object expected) {
        boolean ok = expected == null ? got == null : expected.equals(got);
        if (ok) { pass++; System.out.println("PASS " + name + " -> " + got); }
        else { fail++; System.out.println("FAIL " + name + " expected=" + expected + " got=" + got); }
    }

    static String disp(DigitVoter.Result r) { return r == null ? null : r.display; }

    static String uncertainAt(DigitVoter.Result r) {
        if (r == null) return null;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < r.uncertain.length; i++) if (r.uncertain[i]) b.append(i);
        return b.toString();
    }

    public static void main(String[] args) {
        // إجماع: قراءتان متطابقتان تُحسمان فورًا بلا خانات غير مؤكدة
        DigitVoter v1 = new DigitVoter();
        expect("single pending", disp(v1.observe("0506891234", 0)), null);
        DigitVoter.Result r1 = v1.observe("0506891234", 400);
        expect("identical pair decides", disp(r1), "0506891234");
        expect("identical pair certain", uncertainAt(r1), "");

        // أغلبية تصحّح خانة ملتبسة: 6 قُرئت 8 مرة و6 مرتين
        DigitVoter v2 = new DigitVoter();
        v2.observe("0508891234", 0);          // 6 -> 8 خطأ
        expect("disagreement waits", disp(v2.observe("0506891234", 400)), null);
        DigitVoter.Result r2 = v2.observe("0506891234", 800); // تطابقان -> حسم
        expect("majority fixes 8->6", disp(r2), "0506891234");
        expect("fixed digit flagged", uncertainAt(r2), "3");

        // تعادل 2-2 عند اكتمال أربع قراءات: أول قراءة + تحذير
        DigitVoter v3 = new DigitVoter();
        v3.observe("0506891234", 0);
        v3.observe("0509891234", 300);        // 6 -> 9
        v3.observe("0506891234", 600);        // تطابق ثانٍ لـ6 يحسم قبل التعادل
        // (الحسم حدث أعلاه) — مجموعة جديدة للتعادل الصرف عبر النافذة
        DigitVoter v3b = new DigitVoter();
        v3b.observe("0506891234", 0);
        expect("tie waits in window", disp(v3b.observe("0509891234", 500)), null);
        DigitVoter.Result r3 = v3b.expire(2100);
        expect("tie expiry keeps first", disp(r3), "0506891234");
        expect("tie digit uncertain", uncertainAt(r3), "3");

        // أربع قراءات مختلفة الخانة الملتبسة: أغلبية 3-1
        DigitVoter v4 = new DigitVoter();
        v4.observe("0561234567", 0);
        v4.observe("0581234567", 300);
        v4.observe("0561234567", 600);        // تطابقان لـ6: حسم فوري
        DigitVoter v4b = new DigitVoter();
        v4b.observe("0561234567", 0);
        v4b.observe("0581234567", 300);
        v4b.observe("0591234567", 600);
        DigitVoter.Result r4 = v4b.observe("0561234567", 900);
        expect("four readings majority", disp(r4), "0561234567");
        expect("four readings flag", uncertainAt(r4), "2");

        // صيغ مختلفة للرقم نفسه تصوّت معًا ولا تفسد التصويت
        DigitVoter v5 = new DigitVoter();
        v5.observe("+966506891234", 0);
        DigitVoter.Result r5 = v5.observe("050 689 1234", 400);
        expect("formats vote together", disp(r5), "0506891234");
        DigitVoter v5b = new DigitVoter();
        v5b.observe("506891234", 0);          // سقط الصفر
        expect("nine digit joins", disp(v5b.observe("0506891234", 400)), "0506891234");

        // قراءات مشوّهة/غير سعودية تُتجاهل
        DigitVoter v6 = new DigitVoter();
        v6.observe("0506891234", 0);
        expect("garbage ignored", disp(v6.observe("12345", 300)), null);
        expect("landline ignored", disp(v6.observe("0112345678", 400)), null);
        expect("still decides after garbage", disp(v6.observe("0506891234", 700)),
                "0506891234");

        // رقمان مختلفان كليًا لا يندمجان في رقم هجين
        DigitVoter v7 = new DigitVoter();
        v7.observe("0501111111", 0);
        v7.observe("0559999999", 300);
        DigitVoter.Result r7 = v7.observe("0559999999", 600);
        expect("distinct numbers separate", disp(r7), "0559999999");
        expect("distinct numbers certain", uncertainAt(r7), "");

        // قراءة وحيدة تنتهي بصمت ولا تُعرض بعد النافذة
        DigitVoter v8 = new DigitVoter();
        v8.observe("0506891234", 0);
        expect("single never expires to result", disp(v8.expire(5000)), null);
        expect("stale single cleared", disp(v8.observe("0506891234", 6000)), null);

        // اختلاف في خانتين ملتبستين معًا يُعلَّم كلاهما
        DigitVoter v9 = new DigitVoter();
        v9.observe("0506891234", 0);
        v9.observe("0509861234", 400);
        DigitVoter.Result r9 = v9.expire(2200);
        expect("two uncertain digits", uncertainAt(r9), "35");

        System.out.println("DigitVoterTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
    }
}
