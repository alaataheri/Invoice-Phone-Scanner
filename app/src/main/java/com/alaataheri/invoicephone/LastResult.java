package com.alaataheri.invoicephone;

/**
 * آخر نتيجة واحدة محفوظة لاستعادتها عند فتح البرنامج (اختيار أبو عيشه):
 * ترميز الخانات غير المؤكدة وقرار الاستعادة، منطق نقي قابل للاختبار.
 */
public final class LastResult {

    public static final String MODE_RESTORE = "restore";
    public static final String MODE_NEW_SCAN = "new_scan";

    private LastResult() {}

    /** خانات غير مؤكدة -> قناع بتات (بت لكل خانة من العشر). */
    public static int encodeUncertain(boolean[] uncertain) {
        int mask = 0;
        if (uncertain != null) {
            for (int i = 0; i < uncertain.length && i < 10; i++) {
                if (uncertain[i]) mask |= (1 << i);
            }
        }
        return mask;
    }

    public static boolean[] decodeUncertain(int mask) {
        boolean[] uncertain = new boolean[10];
        for (int i = 0; i < 10; i++) uncertain[i] = (mask & (1 << i)) != 0;
        return uncertain;
    }

    /** الاستعادة هي الافتراضي؛ تُعرض فقط إن وُجد رقم سعودي محفوظ سليم. */
    public static boolean shouldRestore(String openMode, String savedNumber) {
        if (MODE_NEW_SCAN.equals(openMode)) return false;
        return savedNumber != null && savedNumber.matches("05[0-9]{8}");
    }
}
