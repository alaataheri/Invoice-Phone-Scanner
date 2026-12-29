import com.alaataheri.invoicephone.RevealTimer;

/** اختبارات مؤقّت الكشف: أقل من 3 ثوانٍ لا يكشف، 3 تكشف، الرفع والحركة يلغيان. */
public class RevealTimerTest {
    private static int passed = 0;

    private static void check(String name, boolean condition) {
        if (!condition) throw new AssertionError(name);
        passed++;
    }

    public static void main(String[] args) {
        RevealTimer t = new RevealTimer();
        check("idle does not fire", !t.shouldFire(100000));

        t.onDown(1000, 50, 50);
        check("under 3s does not fire", !t.shouldFire(3999));
        check("exactly 3s fires", t.shouldFire(4000));
        check("fires only once", !t.shouldFire(9000));

        t.onDown(10000, 50, 50);
        t.cancel(); // رفع الإصبع قبل 3 ثوانٍ
        check("release before 3s cancels", !t.shouldFire(20000));

        t.onDown(30000, 50, 50);
        t.onMove(52, 58, 24); // حركة صغيرة ضمن الحد: يبقى
        check("small move keeps holding", t.isHolding());
        check("still fires after small move", t.shouldFire(33000));

        t.onDown(40000, 50, 50);
        t.onMove(50, 90, 24); // تمرير عمودي يتجاوز الحد
        check("scroll move cancels", !t.isHolding());
        check("cancelled by move does not fire", !t.shouldFire(50000));

        t.onDown(60000, 50, 50);
        t.onMove(90, 50, 24); // حركة أفقية تتجاوز الحد
        check("horizontal move cancels", !t.shouldFire(70000));

        System.out.println("RevealTimerTest: " + passed + " passed");
    }
}
