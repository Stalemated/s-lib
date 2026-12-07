package com.stalemated.lib.util.math;

/**
 * Computes the scroll offset of text that is wider than its space.
 */
public final class ScrollMathUtil {

    private static final long LONGEST_LEG_MS = Long.MAX_VALUE / 4;

    private ScrollMathUtil() {}

    /**
     * Calculates the horizontal pixel offset for a ping-pong scroll cycle with pauses at
     * both ends.
     *
     * @param overflowWidth number of pixels the text is wider than the visible area; 0 or fewer returns 0 immediately without checking the other arguments
     * @param speedPixelsPerSecond scroll speed in pixels per second; must be finite and greater than 0 when {@code overflowWidth > 0}
     * @param pauseMs pause duration in milliseconds at the start and end of each sweep; must be 0 or greater when {@code overflowWidth > 0}
     * @param elapsedTime elapsed milliseconds since the scroll cycle began
     * @return horizontal offset in pixels, from 0 to {@code overflowWidth}
     * @throws IllegalArgumentException if {@code overflowWidth > 0} and {@code speedPixelsPerSecond} is not finite and greater than 0, or {@code pauseMs} is negative
     */
    public static int calculateScrollOffset(int overflowWidth, double speedPixelsPerSecond, long pauseMs, long elapsedTime) {
        if (overflowWidth <= 0) return 0;
        if (!Double.isFinite(speedPixelsPerSecond) || speedPixelsPerSecond <= 0) {
            throw new IllegalArgumentException("speedPixelsPerSecond must be finite and greater than 0, got " + speedPixelsPerSecond);
        }
        if (pauseMs < 0) {
            throw new IllegalArgumentException("pauseMs must be 0 or greater, got " + pauseMs);
        }

        double speed = speedPixelsPerSecond / 1000.0;
        long travelTime = MathUtils.clamp((long) (overflowWidth / speed), 1, LONGEST_LEG_MS);
        double progress = getProgress(pauseMs, elapsedTime, travelTime);

        return (int) (progress * overflowWidth);
    }

    private static double getProgress(long pauseMs, long elapsedTime, long travelTime) {
        long pause = Math.min(pauseMs, LONGEST_LEG_MS);
        long halfCycle = travelTime + pause;
        long totalCycle = 2 * halfCycle;
        long cycleTime = Math.floorMod(elapsedTime, totalCycle);

        double progress;
        if (cycleTime < pause) {
            progress = 0.0; // Start pause
        } else if (cycleTime < halfCycle) {
            progress = (double) (cycleTime - pause) / travelTime; // Moving right
        } else if (cycleTime < halfCycle + pause) {
            progress = 1.0; // End pause
        } else {
            progress = 1.0 - ((double) (cycleTime - (halfCycle + pause)) / travelTime); // Moving left
        }
        return progress;
    }
}
