package com.itmecasey.barelyheard.client;

/** The colors of the sixteen dyes, in the order the library's color picker shows them. */
final class Dyes {
    private static final int[] COLORS = {0xFFF9FFFE, 0xFFF9801D, 0xFFC74EBD, 0xFF3AB3DA, 0xFFFED83D, 0xFF80C71F,
            0xFFF38BAA, 0xFF474F52, 0xFF9D9D97, 0xFF169C9C, 0xFF8932B8, 0xFF3C44AA, 0xFF835432, 0xFF5E7C16,
            0xFFB02E26, 0xFF1D1D21};

    private Dyes() {
    }

    static int color(int index) {
        return COLORS[index];
    }

    static int index(int color) {
        for (int i = 0; i < COLORS.length; i++) {
            if (COLORS[i] == color) {
                return i;
            }
        }
        return -1;
    }
}
