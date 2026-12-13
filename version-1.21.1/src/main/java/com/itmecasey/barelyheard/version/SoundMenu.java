package com.itmecasey.barelyheard.version;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;

public final class SoundMenu {
    private SoundMenu() {
    }

    public static boolean is(Screen screen) {
        return screen instanceof SoundOptionsScreen;
    }
}
