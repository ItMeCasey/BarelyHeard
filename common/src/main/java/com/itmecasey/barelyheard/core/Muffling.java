package com.itmecasey.barelyheard.core;

/** The muffler block's numbers. */
public final class Muffling {
    /** Blocks reached each way from the muffler, by tier 1 to 5. */
    private static final int[] RADIUS = {4, 8, 16, 32, 64};
    public static final int TIERS = RADIUS.length;
    public static final int DEFAULT_PERCENT = 25;

    /** Redstone settings, in the order of the library's redstone button. */
    public static final int IGNORE = 0;
    public static final int NEEDS_SIGNAL = 1;
    public static final int NEEDS_NO_SIGNAL = 2;

    private Muffling() {
    }

    public static int radius(int tier) {
        return RADIUS[Math.max(1, Math.min(TIERS, tier)) - 1];
    }

    /** Whether a listener is inside the cube; offsets are from the muffler's center. */
    public static boolean reaches(int tier, double dx, double dy, double dz) {
        double reach = radius(tier) + 0.5;
        return Math.abs(dx) <= reach && Math.abs(dy) <= reach && Math.abs(dz) <= reach;
    }

    public static boolean active(int redstoneMode, boolean powered) {
        return switch (redstoneMode) {
            case NEEDS_SIGNAL -> powered;
            case NEEDS_NO_SIGNAL -> !powered;
            default -> true;
        };
    }
}
