package com.alaataheri.invoicephone;

/**
 * منطق رجوع النظام (زر/إيماءة الجوال) نقيًا قابلًا للاختبار:
 * الحوار أولًا، ثم السجل، ثم الإعدادات، ثم لوحة النتيجة، والخروج من الكاميرا فقط.
 */
public final class BackNavigation {

    public enum Action { CLOSE_DIALOG, CLOSE_HISTORY, CLOSE_SETTINGS, RESCAN, EXIT }

    private BackNavigation() {}

    public static Action decide(boolean dialogOpen, boolean historyVisible,
                                boolean settingsVisible, boolean resultVisible) {
        if (dialogOpen) return Action.CLOSE_DIALOG;
        if (historyVisible) return Action.CLOSE_HISTORY;
        if (settingsVisible) return Action.CLOSE_SETTINGS;
        if (resultVisible) return Action.RESCAN;
        return Action.EXIT;
    }
}
