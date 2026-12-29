import com.alaataheri.invoicephone.HistoryLog;

/** اختبارات سجل الأرقام بأرقام وهمية فقط. */
public class HistoryLogTest {
    private static int passed = 0;

    private static void check(String name, boolean cond) {
        if (!cond) throw new AssertionError(name);
        passed++;
    }

    public static void main(String[] args) {
        HistoryLog log = new HistoryLog();

        // إضافة قيد: عُرض فقط بلا أفعال
        HistoryLog.Entry a = log.add("0501234567", HistoryLog.SOURCE_CAMERA, 1000);
        check("add size", log.size() == 1);
        check("shown only", a.shownOnly());
        check("source", HistoryLog.SOURCE_CAMERA.equals(a.source));

        // شارة اتصال ثم واتساب على نفس القيد، دون قيد جديد
        check("mark call", log.markCall(a.id, 2000));
        check("call time", log.byId(a.id).callAt == 2000);
        check("mark wa", log.markWhatsApp(a.id, 3000, "WhatsApp Business"));
        check("wa label", "WhatsApp Business".equals(log.byId(a.id).whatsAppLabel));
        check("still one entry", log.size() == 1);
        check("not shown only", !log.byId(a.id).shownOnly());
        check("mark copy", log.markCopy(a.id, 4000) && log.byId(a.id).copyAt == 4000);

        // تصحيح رقم/مرشح بديل يحدّث نفس القيد
        check("update number", log.updateNumber(a.id, "0507654321"));
        check("number updated", "0507654321".equals(log.byId(a.id).number));
        check("bad id update", !log.updateNumber(9999, "0500000000"));
        check("bad id mark", !log.markCall(9999, 1));

        // الاستعادة تربط بأحدث قيد بنفس الرقم ولا تنشئ قيدًا
        HistoryLog.Entry b = log.add("0507654321", HistoryLog.SOURCE_GALLERY, 5000);
        check("latest id for number", log.latestIdForNumber("0507654321") == b.id);
        check("unknown number id", log.latestIdForNumber("0599999999") == -1);
        check("restore no dup", log.size() == 2);

        // الأحدث أولًا + بحث جزئي
        check("newest first", log.newestFirst("").get(0).id == b.id);
        check("search partial", log.newestFirst("7654").size() == 2);
        check("search none", log.newestFirst("1111").isEmpty());
        check("search ignores symbols", log.newestFirst("050-765").size() == 2);

        // حذف قيد واحد
        check("delete", log.delete(b.id) && log.size() == 1);
        check("delete missing", !log.delete(b.id));

        // حفظ/استرجاع يحفظ الشارات والاسم والمعرّفات التالية
        String data = log.serialize();
        HistoryLog back = HistoryLog.deserialize(data);
        check("roundtrip size", back.size() == 1);
        HistoryLog.Entry r = back.newestFirst("").get(0);
        check("roundtrip fields", r.callAt == 2000 && r.whatsAppAt == 3000
                && r.copyAt == 4000
                && "WhatsApp Business".equals(r.whatsAppLabel)
                && "0507654321".equals(r.number));
        HistoryLog.Entry c = back.add("0512345678", HistoryLog.SOURCE_MANUAL, 6000);
        check("id continues", c.id > r.id);
        check("deserialize garbage", HistoryLog.deserialize("junk\n|||\n").isEmpty());
        check("deserialize null", HistoryLog.deserialize(null).isEmpty());

        // الحد الأقصى 500: الأقدم يُحذف تلقائيًا
        HistoryLog big = new HistoryLog();
        long firstId = -1;
        for (int i = 0; i < HistoryLog.MAX_ENTRIES + 5; i++) {
            HistoryLog.Entry e = big.add("0500000" + (100 + i),
                    HistoryLog.SOURCE_CAMERA, i);
            if (i == 0) firstId = e.id;
        }
        check("cap size", big.size() == HistoryLog.MAX_ENTRIES);
        check("oldest dropped", big.byId(firstId) == null);
        check("newest kept", big.newestFirst("").get(0).shownAt
                == HistoryLog.MAX_ENTRIES + 4);

        // مسح كامل
        big.clear();
        check("clear", big.isEmpty() && big.serialize().isEmpty());

        System.out.println("HistoryLogTest: " + passed + " passed");
    }
}
