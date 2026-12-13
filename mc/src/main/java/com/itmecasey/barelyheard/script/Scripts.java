package com.itmecasey.barelyheard.script;

import com.itmecasey.barelyheard.block.MufflerBlockEntity;
import com.itmecasey.barelyheard.core.Settings;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;

/** What the game tells the scripts, and what they share with it. */
public final class Scripts {
    /** The player's settings; the client loads and saves this same object. */
    public static final Settings SETTINGS = new Settings();
    static Supplier<List<String>> recent = List::of;

    private Scripts() {
    }

    public static void recent(Supplier<List<String>> source) {
        recent = source;
    }

    public static void mufflerChanged(MufflerBlockEntity muffler) {
        if (muffler.getLevel() instanceof ServerLevel && ScriptEvents.listening(ScriptEvents.MUFFLER_CHANGED)) {
            ScriptEvents.fire(ScriptEvents.MUFFLER_CHANGED, MufflerView.of(muffler));
        }
    }
}
