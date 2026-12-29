package com.alaataheri.invoicephone;

/**
 * مؤقّت كشف نقي قابل للاختبار: ضغط متواصل 3 ثوانٍ كاملة دون حركة.
 * الرفع أو الإلغاء أو تجاوز حد الحركة قبلها يلغي، ولا يكشف إلا مرة واحدة.
 */
public final class RevealTimer {

    public static final long HOLD_MS = 3000;

    private boolean holding = false;
    private boolean fired = false;
    private long downAt = 0;
    private float downX = 0;
    private float downY = 0;

    public void onDown(long nowMs, float x, float y) {
        holding = true;
        fired = false;
        downAt = nowMs;
        downX = x;
        downY = y;
    }

    /** حركة تتجاوز الحد (تمرير) تلغي الضغط. */
    public void onMove(float x, float y, float slopPx) {
        if (!holding) return;
        if (Math.abs(x - downX) > slopPx || Math.abs(y - downY) > slopPx) {
            cancel();
        }
    }

    public void cancel() {
        holding = false;
    }

    public boolean isHolding() {
        return holding;
    }

    /** true مرة واحدة فقط عند اكتمال 3 ثوانٍ من ضغط متواصل. */
    public boolean shouldFire(long nowMs) {
        if (!holding || fired) return false;
        if (nowMs - downAt < HOLD_MS) return false;
        fired = true;
        holding = false;
        return true;
    }
}
