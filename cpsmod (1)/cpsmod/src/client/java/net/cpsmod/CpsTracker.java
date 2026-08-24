package net.cpsmod;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Keeps a rolling one-second window of click timestamps and reports
 * current clicks-per-second for the left and right mouse buttons.
 */
public class CpsTracker {

    public static final CpsTracker INSTANCE = new CpsTracker();

    /** CPS at/above this value is flagged on the HUD. */
    public static final int THRESHOLD = 20;

    private static final long WINDOW_MS = 1000L;

    private final Deque<Long> leftClicks = new ArrayDeque<>();
    private final Deque<Long> rightClicks = new ArrayDeque<>();

    private int lastLeftCps = 0;
    private int lastRightCps = 0;

    private CpsTracker() {
    }

    public void onLeftClick() {
        leftClicks.addLast(System.currentTimeMillis());
    }

    public void onRightClick() {
        rightClicks.addLast(System.currentTimeMillis());
    }

    /** Call once per client tick (or per frame) to prune old entries and refresh counts. */
    public void update() {
        long now = System.currentTimeMillis();
        prune(leftClicks, now);
        prune(rightClicks, now);
        lastLeftCps = leftClicks.size();
        lastRightCps = rightClicks.size();
    }

    private void prune(Deque<Long> deque, long now) {
        while (!deque.isEmpty() && now - deque.peekFirst() > WINDOW_MS) {
            deque.pollFirst();
        }
    }

    public int getLeftCps() {
        return lastLeftCps;
    }

    public int getRightCps() {
        return lastRightCps;
    }

    /** The higher of the two — what we display and compare against the threshold. */
    public int getMaxCps() {
        return Math.max(lastLeftCps, lastRightCps);
    }

    public boolean isOverThreshold() {
        return getMaxCps() >= THRESHOLD;
    }
}
