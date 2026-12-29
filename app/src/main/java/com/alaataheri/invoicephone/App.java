package com.alaataheri.invoicephone;

import android.app.Application;
import android.content.Context;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * شبكة أمان تشخيصية: يحفظ آخر stack trace عند أي انهيار في تخزين البرنامج،
 * فيعرضه MainActivity عند الفتح التالي قابلًا للنسخ/المشاركة بدل التخمين.
 * يُثبَّت في attachBaseContext ليلتقط حتى انهيارات موفّري المكتبات التي تعمل
 * قبل onCreate. لا يبتلع الانهيار: يمرّره للمعالج الافتراضي بعد الحفظ.
 */
public class App extends Application {

    static final String CRASH_FILE = "last-crash.txt";

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        installCrashHandler(base);
    }

    private void installCrashHandler(final Context ctx) {
        final Thread.UncaughtExceptionHandler previous =
                Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try {
                StringWriter sw = new StringWriter();
                error.printStackTrace(new PrintWriter(sw));
                String stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                        .format(new Date());
                File f = new File(ctx.getFilesDir(), CRASH_FILE);
                try (FileWriter w = new FileWriter(f, false)) {
                    w.write(stamp + " thread=" + thread.getName() + "\n");
                    w.write(sw.toString());
                }
            } catch (Throwable ignored) {
                // الحفظ التشخيصي لا يجب أن يمنع المعالجة الافتراضية أبدًا
            }
            if (previous != null) {
                previous.uncaughtException(thread, error);
            } else {
                android.os.Process.killProcess(android.os.Process.myPid());
                System.exit(10);
            }
        });
    }
}
