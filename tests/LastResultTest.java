import com.alaataheri.invoicephone.LastResult;

import java.util.Arrays;

/** اختبارات استعادة آخر فاتورة: ترميز الخانات وقرار الفتح، بأرقام وهمية. */
public class LastResultTest {
    private static int passed = 0;

    private static void check(String name, boolean condition) {
        if (!condition) throw new AssertionError(name);
        passed++;
    }

    public static void main(String[] args) {
        boolean[] uncertain = new boolean[10];
        uncertain[4] = true;
        uncertain[9] = true;
        check("uncertain roundtrip", Arrays.equals(uncertain,
                LastResult.decodeUncertain(LastResult.encodeUncertain(uncertain))));
        check("uncertain empty", LastResult.encodeUncertain(new boolean[10]) == 0);
        check("uncertain null", LastResult.encodeUncertain(null) == 0);
        check("decode zero", Arrays.equals(new boolean[10],
                LastResult.decodeUncertain(0)));

        check("restore default null mode",
                LastResult.shouldRestore(null, "0501234567"));
        check("restore explicit",
                LastResult.shouldRestore(LastResult.MODE_RESTORE, "0501234567"));
        check("new scan mode",
                !LastResult.shouldRestore(LastResult.MODE_NEW_SCAN, "0501234567"));
        check("no saved number", !LastResult.shouldRestore(null, null));
        check("bad saved number", !LastResult.shouldRestore(null, "12345"));
        check("non-saudi saved", !LastResult.shouldRestore(null, "1234567890"));
        System.out.println("LastResultTest: " + passed + " passed");
    }
}
