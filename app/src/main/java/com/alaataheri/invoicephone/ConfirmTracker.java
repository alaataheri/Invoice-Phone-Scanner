package com.alaataheri.invoicephone;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * تأكيد رقم الكاميرا الحية بنافذة زمنية لا بإطارين متتاليين صارمين:
 * الرقم نفسه مرتين خلال WINDOW_MS يكفي، لأن اهتزاز اليد قد يبدّل خانة
 * أو يخفي الرقم في إطار بينهما فيصفّر عدّاد التتالي الصارم.
 * مرشح سعودي وحيد عالي الثقة (قرب كلمة العميل/جوال) يُقبل فورًا،
 * والرقم يبقى قابلًا للتعديل في لوحة النتيجة.
 */
public final class ConfirmTracker {

    static final long WINDOW_MS = 4000;
    static final int HIGH_CONFIDENCE_SCORE = 120;

    private static final class Sighting {
        final PhoneExtractor.Candidate candidate;
        final long at;

        Sighting(PhoneExtractor.Candidate candidate, long at) {
            this.candidate = candidate;
            this.at = at;
        }
    }

    private final List<Sighting> sightings = new ArrayList<>();

    /**
     * تسجيل مرشحي إطار واحد. يرجع المرشح المؤكد إن اكتمل التأكيد، وإلا null.
     */
    public synchronized PhoneExtractor.Candidate observe(
            List<PhoneExtractor.Candidate> candidates, long now) {
        prune(now);
        if (candidates == null || candidates.isEmpty()) return null;
        if (candidates.size() == 1) {
            PhoneExtractor.Candidate only = candidates.get(0);
            if (only.saudi && only.score >= HIGH_CONFIDENCE_SCORE) {
                sightings.clear();
                return only;
            }
        }
        for (PhoneExtractor.Candidate c : candidates) {
            boolean seenBefore = false;
            for (Sighting s : sightings) {
                if (s.candidate.international.equals(c.international)) {
                    seenBefore = true;
                    break;
                }
            }
            if (seenBefore) {
                sightings.clear();
                return c;
            }
        }
        for (PhoneExtractor.Candidate c : candidates) {
            sightings.add(new Sighting(c, now));
        }
        return null;
    }

    private void prune(long now) {
        Iterator<Sighting> it = sightings.iterator();
        while (it.hasNext()) {
            if (now - it.next().at > WINDOW_MS) it.remove();
        }
    }

    public synchronized void clear() {
        sightings.clear();
    }
}
