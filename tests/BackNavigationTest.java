import com.alaataheri.invoicephone.BackNavigation;

/** اختبارات حالات رجوع النظام: حوار، سجل، إعدادات، نتيجة، كاميرا. */
public class BackNavigationTest {
    private static int passed = 0;

    private static void check(String name, BackNavigation.Action expected,
                              boolean dialog, boolean history,
                              boolean settings, boolean result) {
        BackNavigation.Action got =
                BackNavigation.decide(dialog, history, settings, result);
        if (got != expected) {
            throw new AssertionError(name + ": expected " + expected + " got " + got);
        }
        passed++;
    }

    public static void main(String[] args) {
        check("dialog over history", BackNavigation.Action.CLOSE_DIALOG, true, true, true, true);
        check("dialog over settings", BackNavigation.Action.CLOSE_DIALOG, true, false, true, true);
        check("dialog over camera", BackNavigation.Action.CLOSE_DIALOG, true, false, false, false);
        check("history over settings", BackNavigation.Action.CLOSE_HISTORY, false, true, true, true);
        check("history over camera", BackNavigation.Action.CLOSE_HISTORY, false, true, false, false);
        check("settings over result", BackNavigation.Action.CLOSE_SETTINGS, false, false, true, true);
        check("settings over camera", BackNavigation.Action.CLOSE_SETTINGS, false, false, true, false);
        check("result to rescan", BackNavigation.Action.RESCAN, false, false, false, true);
        check("camera exits", BackNavigation.Action.EXIT, false, false, false, false);
        System.out.println("BackNavigationTest: " + passed + " passed");
    }
}
